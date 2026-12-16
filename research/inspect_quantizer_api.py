from pathlib import Path
root=Path('/root/openjev-research/.venv-converter/lib/python3.13/site-packages/ai_edge_quantizer')
print((root/'__init__.py').read_text())
for name in ['quantizer.py','recipe.py','quantizer_utils.py']:
 p=root/name
 if p.exists(): print('\nFILE',name,'\n',p.read_text()[:23000])
print('FILES', list(root.glob('*.py')))
