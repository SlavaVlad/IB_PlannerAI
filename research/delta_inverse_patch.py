import ast
from pathlib import Path
import torch
from transformers.models.qwen3_5 import modeling_qwen3_5 as module


def install():
    source = Path(module.__file__).read_text()
    tree = ast.parse(source)
    node = next(n for n in tree.body if isinstance(n, ast.FunctionDef)
                and n.name == 'torch_chunk_gated_delta_rule')
    function = '\n'.join(source.splitlines()[node.lineno-1:node.end_lineno])
    old = '''        for i in range(1, chunk_size):
            row = ut_system[..., i, :i].clone()
            sub = ut_system[..., :i, :i].clone()
            ut_system[..., i, :i] = row + (row.unsqueeze(-1) * sub).sum(-2)
        ut_system = ut_system + torch.eye(chunk_size, dtype=ut_system.dtype, device=ut_system.device)'''
    new = '''        blocks = [torch.eye(1, dtype=ut_system.dtype, device=ut_system.device).expand(*ut_system.shape[:-2], 1, 1) for _ in range(chunk_size)]
        width = 1
        while width < chunk_size:
            merged = []
            for index in range(0, len(blocks), 2):
                left, right = blocks[index], blocks[index + 1]
                offset = index * width
                lower = ut_system[..., offset + width:offset + 2 * width, offset:offset + width]
                cross = (right @ lower) @ left
                top = torch.cat((left, torch.zeros_like(left)), dim=-1)
                bottom = torch.cat((cross, right), dim=-1)
                merged.append(torch.cat((top, bottom), dim=-2))
            blocks = merged
            width *= 2
        ut_system = blocks[0]'''
    assert old in function
    namespace = dict(vars(module))
    exec(compile(function.replace(old, new), '<openjev-nilpotent-inverse>', 'exec'), namespace)
    module.torch_chunk_gated_delta_rule = namespace['torch_chunk_gated_delta_rule']
