import hashlib
import importlib.util
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location('package_apks', Path(__file__).parents[1] / 'package_apks.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class PackageApksTest(unittest.TestCase):
    @staticmethod
    def apk(path, payload):
        path.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(path, 'w') as archive:
            archive.writestr('AndroidManifest.xml', payload)

    def test_read_only_container_output_is_never_modified(self):
        with tempfile.TemporaryDirectory() as root:
            source = Path(root) / 'container'
            apk = source / 'PAL3.apk'
            self.apk(apk, b'original APK bytes')
            original = apk.read_bytes()
            source.chmod(0o555)
            apk.chmod(0o444)
            try:
                target = Path(root) / 'runner' / 'android'
                outputs = module.package(source, target)
                self.assertEqual(outputs, [target / 'PAL3.apk'])
                self.assertEqual(outputs[0].read_bytes(), original)
                self.assertFalse((source / 'SHA256SUMS.txt').exists())
                self.assertEqual((target / 'SHA256SUMS.txt').read_text(),
                                 hashlib.sha256(original).hexdigest() + '  PAL3.apk\n')
            finally:
                source.chmod(0o755)
                apk.chmod(0o644)

    def test_same_filename_in_separate_build_subfolders_is_preserved(self):
        with tempfile.TemporaryDirectory() as root:
            source, target = Path(root) / 'source', Path(root) / 'output'
            self.apk(source / 'arm64' / 'PAL3.apk', b'arm64')
            self.apk(source / 'armv7' / 'PAL3.apk', b'armv7')
            outputs = module.package(source, target)
            self.assertEqual(len(outputs), 2)
            self.assertNotEqual(outputs[0].read_bytes(), outputs[1].read_bytes())
            self.assertIn('arm64/PAL3.apk', (target / 'SHA256SUMS.txt').read_text())

    def test_missing_or_incomplete_build_never_creates_artifacts(self):
        with tempfile.TemporaryDirectory() as root:
            source, target = Path(root) / 'source', Path(root) / 'output'
            with self.assertRaises(ValueError):
                module.package(source, target)
            source.mkdir()
            (source / 'PAL3.apk').write_bytes(b'incomplete')
            with self.assertRaises(ValueError):
                module.package(source, target)
            self.assertFalse(target.exists())


if __name__ == '__main__':
    unittest.main()
