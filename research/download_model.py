import argparse
import json
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description='Explicit download of pinned OpenJev artifacts, not inference.')
    parser.add_argument('--output', type=Path, default=Path(__file__).with_name('models') / 'openjev-0.8b')
    args = parser.parse_args()
    from huggingface_hub import snapshot_download
    manifest = json.loads(Path(__file__).with_name('manifest.json').read_text(encoding='utf-8'))
    model = manifest['openjev']
    snapshot = Path(snapshot_download(repo_id=model['repository'], revision=model['revision'],
                                    allow_patterns=[model['subfolder'] + '/*'], local_dir=args.output))
    print(snapshot / model['subfolder'])


if __name__ == '__main__':
    main()
