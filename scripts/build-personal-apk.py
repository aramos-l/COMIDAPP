#!/usr/bin/env python3
"""Build a signed personal APK. Private signing material stays in ignored .signing/."""
import json, os, pathlib, secrets, subprocess
root = pathlib.Path(__file__).resolve().parents[1]
signing = root / '.signing'
signing.mkdir(mode=0o700, exist_ok=True)
config = signing / 'credentials.json'
keystore = signing / 'comidapp.jks'
if config.exists():
    credentials = json.loads(config.read_text())
    if not keystore.exists():
        raise SystemExit('Falta el almacén de firma. Restaura .signing/ desde tu copia segura.')
else:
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
env = dict(os.environ, **credentials, COMIDAPP_KEYSTORE=str(keystore))
subprocess.run([str(root / 'gradlew'), 'assembleRelease'], cwd=root, env=env, check=True)
print('APK: app/build/outputs/apk/release/app-release.apk')
print('Conserva una copia privada de .signing/: hace falta para actualizar sin desinstalar.')
