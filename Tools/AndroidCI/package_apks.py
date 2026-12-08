"""Copy APKs from container-owned build output into a runner-owned artifact folder."""
import argparse
import hashlib
from pathlib import Path
import shutil
import zipfile


def package(source: Path, destination: Path) -> list[Path]:
    apks = sorted(source.rglob('*.apk'))
    if not apks:
        raise ValueError(f'Unity did not produce an APK under {source}')
    # Validate before writing any output; never publish an interrupted APK.
    for apk in apks:
        if not zipfile.is_zipfile(apk):
            raise ValueError(f'Not a complete APK/ZIP: {apk}')
    destination.mkdir(parents=True, exist_ok=True)
    records = []
    outputs = []
    for apk in apks:
        relative = apk.relative_to(source)
        output = destination / relative
        output.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(apk, output)
        with output.open('rb') as data:
            digest = hashlib.file_digest(data, 'sha256').hexdigest()
        records.append(f'{digest}  {relative.as_posix()}\n')
        outputs.append(output)
    # Source can be read-only: no checksum or metadata is written there.
    (destination / 'SHA256SUMS.txt').write_text(''.join(records), encoding='utf-8')
    return outputs


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=Path('build/Android'))
    parser.add_argument('--destination', type=Path, default=Path('ci-output/android'))
    args = parser.parse_args()
    try:
        outputs = package(args.source, args.destination)
    except ValueError as error:
        parser.exit(1, f'{error}\n')
    for output in outputs:
        print(f'Packaged {output} ({output.stat().st_size} bytes)')
