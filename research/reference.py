import argparse
import hashlib
import importlib.metadata
import json
from pathlib import Path
import platform
import time


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--model-dir', type=Path, required=True)
    parser.add_argument('--cases', type=Path, default=Path(__file__).with_name('cases.json'))
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--max-length', type=int, default=512)
    parser.add_argument('--dtype', choices=['float32', 'bfloat16'], default='float32')
    args = parser.parse_args()
    if args.max_length < 1:
        parser.error('--max-length must be positive')
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer

    torch.manual_seed(0)
    model_dir = args.model_dir.resolve()
    tokenizer = AutoTokenizer.from_pretrained(model_dir, local_files_only=True, trust_remote_code=False)
    tokenizer.padding_side = 'right'
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token
    model = AutoModelForSequenceClassification.from_pretrained(
        model_dir, local_files_only=True, trust_remote_code=False,
        dtype=getattr(torch, args.dtype), attn_implementation='eager',
    ).to('cpu').eval()
    labels = [model.config.id2label[i].lower() for i in range(3)]
    if labels != ['contradiction', 'entailment', 'neutral']:
        raise ValueError(f'Unexpected label mapping: {labels}')
    text_config = model.config.get_text_config()
    if text_config.pad_token_id is None:
        text_config.pad_token_id = tokenizer.pad_token_id
    backbone = getattr(model, model.base_model_prefix)
    template = getattr(model.config, 'nli_template', None) or 'Premise: {premise}\nHypothesis: {hypothesis}'
    results = []
    for case in json.loads(args.cases.read_text(encoding='utf-8')):
        rows = []
        for label, criterion in case['options'].items():
            hypothesis = f'The answer to "{case["question"]}" is {label}: {criterion}'
            text = template.format(premise=case['state'].strip(), hypothesis=hypothesis.strip())
            encoded = tokenizer(text, return_tensors='pt', truncation=False)
            count = encoded['input_ids'].shape[1]
            if count > args.max_length:
                raise ValueError(f'{case["id"]}/{label}: {count} tokens; truncation forbidden')
            start = time.perf_counter()
            with torch.inference_mode():
                hidden = backbone(**encoded, use_cache=False).last_hidden_state
                last = encoded['attention_mask'].sum(1) - 1
                pooled = hidden[torch.arange(hidden.shape[0]), last]
                logits = model.score(pooled).float()
                if logits.shape != (1, 3) or not torch.isfinite(logits).all():
                    raise ValueError('Expected three finite NLI logits')
                probabilities = torch.softmax(logits, -1)[0]
                log_entailment = torch.log_softmax(logits, -1)[0, 1].item()
            rows.append(dict(option=label, hypothesis=hypothesis, text=text,
                             input_ids=encoded['input_ids'][0].tolist(),
                             attention_mask=encoded['attention_mask'][0].tolist(),
                             last_nonpad_index=last.item(), logits=logits[0].tolist(),
                             nli_probabilities=probabilities.tolist(), log_entailment=log_entailment,
                             elapsed_seconds=time.perf_counter() - start))
        scores = torch.softmax(torch.tensor([r['log_entailment'] for r in rows], dtype=torch.float64), 0)
        for row, score in zip(rows, scores.tolist()):
            row['relative_score'] = score
        results.append(dict(id=case['id'], rows=rows,
                            ranking=[r['option'] for r in sorted(rows, key=lambda r: r['relative_score'], reverse=True)]))
    checksums = {}
    for path in sorted(model_dir.iterdir()):
        if path.is_file():
            digest = hashlib.sha256()
            with path.open('rb') as source:
                for block in iter(lambda: source.read(8 * 1024 * 1024), b''):
                    digest.update(block)
            checksums[path.name] = digest.hexdigest()
    output = dict(schema_version=1, python=platform.python_version(), device='cpu', dtype=args.dtype,
                  versions={p: importlib.metadata.version(p) for p in ['torch', 'transformers', 'huggingface-hub', 'safetensors', 'numpy']},
                  template=template, model_files_sha256=checksums,
                  cases_sha256=hashlib.sha256(args.cases.read_bytes()).hexdigest(), results=results)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(output, ensure_ascii=False, indent=2, allow_nan=False), encoding='utf-8')


if __name__ == '__main__':
    main()
