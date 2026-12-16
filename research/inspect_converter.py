from pathlib import Path
root = Path('/root/openjev-research/.venv-converter/lib/python3.13/site-packages/litert_torch')
for path in root.rglob('*.py'):
    if any(part in {'generative', 'test', 'tests'} for part in path.parts):
        continue
    lines = path.read_text().splitlines()
    matches = [(i, line) for i, line in enumerate(lines, 1) if any(word in line.lower() for word in ['stablehlo', 'converter_flags', 'enable_x64'])]
    if matches:
        print('\nFILE', path)
        for i, line in matches:
            print(i, line)
