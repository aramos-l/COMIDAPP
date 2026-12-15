#!/usr/bin/env python3
"""Build a signed personal APK. Private signing material stays in ignored .signing/."""
import base64, hashlib, sys, json, os, pathlib, secrets, subprocess
root = pathlib.Path(__file__).resolve().parents[1]
signing = pathlib.Path(os.environ['RUNNER_TEMP']) / 'comidapp-signing' if os.environ.get('GITHUB_ACTIONS') else root / '.signing'
signing.mkdir(mode=0o700, exist_ok=True)
config = signing / 'credentials.json'
keystore = signing / 'comidapp.jks'
archive = signing / 'ComidApp-firma.txt'
bundle = os.environ.get('COMIDAPP_SIGNING')
if bundle and not config.exists() and not keystore.exists():
    content = json.loads(base64.b64decode(bundle, validate=True))
    keystore.write_bytes(base64.b64decode(content['jks'], validate=True))
    config.write_text(json.dumps(content['credentials']))
if config.exists():
    credentials = json.loads(config.read_text())
    if not keystore.exists():
        raise SystemExit('Falta el almacén de firma. Restaura .signing/ desde tu copia segura.')
else:
    if '--initialize' not in sys.argv:
        raise SystemExit('Restaura la firma de ComidApp. No se generará una clave distinta.')
    if keystore.exists():
        raise SystemExit('Ya existe una clave sin credentials.json. No se sobrescribirá.')
    password = secrets.token_urlsafe(32)
    credentials = {'COMIDAPP_STORE_PASSWORD': password, 'COMIDAPP_KEY_PASSWORD': password,
                   'COMIDAPP_KEY_ALIAS': 'comidapp'}
    env = dict(os.environ, **credentials)
    subprocess.run(['keytool', '-genkeypair', '-keystore', str(keystore), '-storetype', 'JKS',
                    '-storepass:env', 'COMIDAPP_STORE_PASSWORD', '-keypass:env', 'COMIDAPP_KEY_PASSWORD',
                    '-alias', 'comidapp', '-keyalg', 'RSA', '-keysize', '3072', '-validity', '10000',
                    '-dname', 'CN=ComidApp personal, O=ComidApp, C=ES'], env=env, check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    config.write_text(json.dumps(credentials))
    config.chmod(0o600)
    keystore.chmod(0o600)
if not archive.exists() and not bundle:
    payload = dict(jks=base64.b64encode(keystore.read_bytes()).decode(), credentials=credentials)
    archive.write_bytes(base64.b64encode(json.dumps(payload).encode()))
    archive.chmod(0o600)
if '--initialize' in sys.argv:
    sys.exit(0)
certificate = subprocess.check_output(['keytool','-exportcert','-keystore',str(keystore),
        '-alias', credentials['COMIDAPP_KEY_ALIAS'], '-storepass:env','COMIDAPP_STORE_PASSWORD'],
        env=dict(os.environ, **credentials), stderr=subprocess.DEVNULL)
if hashlib.sha256(certificate).hexdigest() != (root / 'scripts/signing.sha256').read_text().strip():
    raise SystemExit('La firma no corresponde a ComidApp Recetas.')
env = dict(os.environ, **credentials, COMIDAPP_KEYSTORE=str(keystore))
env.pop('COMIDAPP_SIGNING', None)
subprocess.run([str(root / 'gradlew'), 'assembleRelease'], cwd=root, env=env, check=True)
print('APK: app/build/outputs/apk/release/app-release.apk')
print('Conserva una copia privada de .signing/: hace falta para actualizar sin desinstalar.')
