import argparse
import json
from pathlib import Path
import time

import torch
from transformers import AutoModelForSequenceClassification


class NliGraph(torch.nn.Module):
    def __init__(self, model):
        super().__init__()
        self.backbone = getattr(model, model.base_model_prefix)
        self.score = model.score

    def forward(self, input_ids, attention_mask):
        hidden = self.backbone(input_ids=input_ids, attention_mask=attention_mask,
                               use_cache=False).last_hidden_state
        last = attention_mask.sum(1) - 1
        pooled = hidden[torch.arange(hidden.shape[0]), last]
        return self.score(pooled).float()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--model-dir', type=Path, required=True)
    parser.add_argument('--reference', type=Path, required=True)
    parser.add_argument('--output-dir', type=Path, required=True)
    parser.add_argument('--convert', action='store_true')
    parser.add_argument('--portable-ops', action='store_true')
    parser.add_argument('--fast-delta-inverse', action='store_true')
    args = parser.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=True)
    torch.manual_seed(0)
    torch.set_num_threads(6)
    if args.fast_delta_inverse:
        from delta_inverse_patch import install
        install()
    model = AutoModelForSequenceClassification.from_pretrained(
        args.model_dir, local_files_only=True, trust_remote_code=False,
        dtype=torch.float32, attn_implementation='eager').eval()
    graph = NliGraph(model).eval()
    if args.portable_ops:
        import types
        from unittest.mock import patch
        from transformers.models.qwen3_5.modeling_qwen3_5 import Qwen3_5TextRotaryEmbedding

        def recompose(self, freq):
            parts = []
            for i in range(freq.shape[-1]):
                axis = 0
                for dim, offset in enumerate((1, 2), start=1):
                    if i % 3 == offset and i < self.mrope_section[dim] * 3:
                        axis = dim
                parts.append(freq[axis, ..., i:i + 1])
            combined = torch.cat(parts, dim=-1)
            return torch.cat((combined, combined), dim=-1)

        for module in graph.modules():
            if isinstance(module, Qwen3_5TextRotaryEmbedding):
                module.recomposition_frequencies = types.MethodType(recompose, module)

        def constant_eye(n, m=None, *, dtype=None, device=None, **kwargs):
            m = n if m is None else m
            return torch.tensor([[int(i == j) for j in range(m)] for i in range(n)],
                                dtype=dtype, device=device, **kwargs)

        eye_patch = patch('torch.eye', constant_eye)
        eye_patch.start()
    reference = json.loads(args.reference.read_text())
    row = reference['results'][0]['rows'][0]
    inputs = (torch.tensor([row['input_ids']]), torch.tensor([row['attention_mask']]))
    expected = torch.tensor([row['logits']])
    with torch.no_grad():
        actual = graph(*inputs)
    torch.testing.assert_close(actual, expected, atol=1e-4, rtol=1e-4)
    print('Eager wrapper matches reference:', actual.tolist(), flush=True)
    start = time.perf_counter()
    exported = torch.export.export(graph, inputs, strict=False)
    print('torch.export succeeded:', len(list(exported.graph.nodes)), 'nodes;',
          time.perf_counter() - start, 'seconds', flush=True)
    with torch.no_grad():
        replay = exported.module()(*inputs)
    torch.testing.assert_close(replay, expected, atol=1e-4, rtol=1e-4)
    print('ExportedProgram replay matches reference:', replay.tolist(), flush=True)
    if args.fast_delta_inverse:
        validation = []
        replay_module = exported.module()
        for case in reference['results'][0]['rows']:
            case_inputs = (torch.tensor([case['input_ids']]), torch.tensor([case['attention_mask']]))
            target = torch.tensor([case['logits']])
            with torch.no_grad():
                result = replay_module(*case_inputs)
            torch.testing.assert_close(result, target, atol=1e-4, rtol=1e-4)
            validation.append(dict(option=case['option'], logits=result.tolist(),
                                   max_abs_error=float((result-target).abs().max())))
            print('Full candidate replay:', validation[-1], flush=True)
        (args.output_dir / 'all-reference-replay.json').write_text(json.dumps(validation, indent=2))
    report = dict(torch=torch.__version__, input_shape=list(inputs[0].shape),
                  logits=actual.tolist(), exported_logits=replay.tolist(),
                  node_count=len(list(exported.graph.nodes)),
                  scope='single unpadded fixed-length input; not general validation')
    (args.output_dir / 'export-probe.json').write_text(json.dumps(report, indent=2))
    if args.convert:
        import litert_torch
        print('Starting LiteRT conversion', flush=True)
        converted = litert_torch.convert(graph, inputs)
        converted.export(str(args.output_dir / 'openjev-nli-fp32.tflite'))
        print('LiteRT graph saved', flush=True)


if __name__ == '__main__':
    main()
