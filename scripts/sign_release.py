"""Sign only prebuilt release artifacts; never pass signing secrets to Gradle."""
import base64
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

PACKAGE = 'net.difilippo.netblem'
REPOSITORY = 'francescodifilippo/netblem'
# Public certificate fingerprints recorded by the signing manager at installation.
APP_CERT = '71dafbbe7cde188faff6b5c86fafc04e366494a70136c737268166172f6e6f73'
UPLOAD_CERT = '83cb18c2fb2bac7267fcc79aeaa463b9eb9dc82f99f6b5daca3f6be73ba5d589'


class Failure(Exception):
    pass


def require(condition, message):
    if not condition:
        raise Failure(message)


def digest(data):
    return hashlib.sha256(data).hexdigest()


def run(args, password=None, *, include_stderr=False):
    env = os.environ.copy()
    env.pop('ANDROID_SIGNING_BUNDLE', None)
    env.pop('KEY_PASSWORD', None)
    if password is not None:
        env['KEY_PASSWORD'] = password
    result = subprocess.run([str(a) for a in args], capture_output=True, env=env)
    # Never echo subprocess output on failure: it might contain private material.
    require(result.returncode == 0, f'{Path(args[0]).name} failed (exit {result.returncode})')
    return result.stdout + result.stderr if include_stderr else result.stdout


def load_bundle(raw):
    require(bool(raw), 'Missing ANDROID_SIGNING_BUNDLE; release signing refused')
    bundle = json.loads(raw)
    require(set(bundle) == {'schema', 'repository', 'application_id', 'app_signing', 'play_upload'}, 'Unrecognized signing bundle schema')
    require(bundle['schema'] == 1 and (bundle['repository'], bundle['application_id']) in {(REPOSITORY, PACKAGE), ('francescodifilippo/apnselector', 'net.difilippo.apnselector')}, 'Signing bundle belongs to another application')
    for key, alias, fingerprint in (('app_signing', 'app-signing', APP_CERT), ('play_upload', 'play-upload', UPLOAD_CERT)):
        item = bundle[key]
        require(isinstance(item, dict) and set(item) == {'alias', 'password', 'pkcs12_base64', 'certificate_sha256'}, 'Invalid key record')
        require(item['alias'] == alias and item['certificate_sha256'] == fingerprint, f'Unexpected {alias} signing identity')
        require(isinstance(item['password'], str) and len(item['password']) >= 32, 'Invalid signing password')
    return bundle


def materialize(key, work):
    path = work / (key['alias'] + '.p12')
    path.write_bytes(base64.b64decode(key['pkcs12_base64'], validate=True))
    path.chmod(0o600)
    cert = run(['keytool', '-exportcert', '-keystore', path, '-storetype', 'PKCS12', '-storepass:env', 'KEY_PASSWORD', '-alias', key['alias']], key['password'])
    require(digest(cert) == key['certificate_sha256'], f'Keystore certificate mismatch: {key["alias"]}')
    return path


def one_file(root, name):
    found = list(root.rglob(name))
    require(len(found) == 1 and found[0].is_file(), f'Expected exactly one {name}')
    return found[0]


def checksum(path):
    value = digest(path.read_bytes())
    path.with_name(path.name + '.sha256').write_text(f'{value}  {path.name}\n')
    return value


def verify_apk(apksigner, apk):
    report = run([apksigner, 'verify', '--verbose', '--print-certs', apk]).decode()
    found = re.findall(r'Signer #\d+ certificate SHA-256 digest:\s*([0-9a-fA-F]{64})', report)
    require([value.lower() for value in found] == [APP_CERT], 'APK signer certificate mismatch')


def verify_aab(aab):
    report = run(['jarsigner', '-J-Duser.language=en', '-J-Duser.country=US', '-verify', '-verbose', '-certs', aab], include_stderr=True).decode(errors='replace')
    require('jar verified.' in report and 'unsigned entries' not in report.lower(), 'AAB signature or coverage verification failed')
    certs = run(['keytool', '-printcert', '-rfc', '-jarfile', aab]).decode(errors='replace')
    matches = re.findall(r'-----BEGIN CERTIFICATE-----\s*(.*?)\s*-----END CERTIFICATE-----', certs, re.S)
    fingerprints = [digest(base64.b64decode(re.sub(r'\s+', '', pem), validate=True)) for pem in matches]
    require(fingerprints == [UPLOAD_CERT], 'AAB signer certificate mismatch')


def main():
    os.umask(0o077)
    bundle = load_bundle(os.environ.pop('ANDROID_SIGNING_BUNDLE', ''))
    sdk = os.environ.get('ANDROID_SDK_ROOT') or os.environ.get('ANDROID_HOME')
    require(bool(sdk), 'Android SDK location is unavailable')
    tools = Path(sdk) / 'build-tools' / '36.0.0'
    apk_src = one_file(Path('unsigned'), 'app-release-unsigned.apk')
    aab_src = one_file(Path('unsigned'), 'app-release.aab')
    apk_dir, aab_dir = Path('dist/apk'), Path('dist/aab')
    apk_dir.mkdir(parents=True, exist_ok=False)
    aab_dir.mkdir(parents=True, exist_ok=False)
    apk, aab = apk_dir / 'netblem.apk', aab_dir / 'netblem.aab'
    with tempfile.TemporaryDirectory(dir=os.environ.get('RUNNER_TEMP')) as tmp:
        work = Path(tmp)
        app, upload = bundle['app_signing'], bundle['play_upload']
        app_key, upload_key = materialize(app, work), materialize(upload, work)
        aligned = work / 'aligned.apk'
        run([tools / 'zipalign', '-f', '-P', '16', '4', apk_src, aligned])
        run([tools / 'apksigner', 'sign', '--ks', app_key, '--ks-type', 'PKCS12', '--ks-key-alias', app['alias'], '--ks-pass', 'env:KEY_PASSWORD', '--key-pass', 'env:KEY_PASSWORD', '--out', apk, aligned], app['password'])
        verify_apk(tools / 'apksigner', apk)
        run([tools / 'zipalign', '-c', '-P', '16', '4', apk])
        badging = run([tools / 'aapt', 'dump', 'badging', apk]).decode(errors='replace')
        require(f"package: name='{PACKAGE}'" in badging, 'APK application ID mismatch')
        run(['jarsigner', '-keystore', upload_key, '-storetype', 'PKCS12', '-storepass:env', 'KEY_PASSWORD', '-keypass:env', 'KEY_PASSWORD', '-sigalg', 'SHA256withRSA', '-digestalg', 'SHA-256', '-signedjar', aab, aab_src, upload['alias']], upload['password'])
        verify_aab(aab)
    print('APK app-signing certificate SHA-256: ' + APP_CERT)
    print('AAB upload certificate SHA-256: ' + UPLOAD_CERT)
    print('APK SHA-256: ' + checksum(apk))
    print('AAB SHA-256: ' + checksum(aab))


if __name__ == '__main__':
    try:
        main()
    except Failure as exc:
        print(f'Error: {exc}', file=sys.stderr)
        sys.exit(1)
    except Exception as exc:
        print(f'Unexpected failure: {type(exc).__name__}', file=sys.stderr)
        sys.exit(1)
