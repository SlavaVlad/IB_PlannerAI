from pathlib import Path
root = Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external')
for pattern in ['*/litert/cc/litert_compiled_model.h', '*/litert/cc/BUILD*']:
    for path in root.glob(pattern):
        print('FILE', path)
        lines = path.read_text().splitlines()
        for i, line in enumerate(lines):
            if any(s in line for s in ['CreateInputBuffers', 'CreateOutputBuffers', 'Expected<void> Run(', 'name = "litert_compiled_model"', 'name = "litert_environment"', 'name = "litert_options"']):
                print('\n'.join(lines[max(0, i-2):i+16]))
