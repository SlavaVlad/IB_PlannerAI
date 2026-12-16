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
    new = '''        identity = torch.eye(chunk_size, dtype=ut_system.dtype, device=ut_system.device)
        inverse = identity
        power = ut_system
        for step in range((chunk_size - 1).bit_length()):
            inverse = inverse + power @ inverse
            if step + 1 < (chunk_size - 1).bit_length():
                power = power @ power
        ut_system = inverse'''
    assert old in function
    namespace = dict(vars(module))
    exec(compile(function.replace(old, new), '<openjev-nilpotent-inverse>', 'exec'), namespace)
    module.torch_chunk_gated_delta_rule = namespace['torch_chunk_gated_delta_rule']
