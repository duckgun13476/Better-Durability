"""Read BDC publication credentials from the local NAS Vault, for Gradle only."""

import json
import ssl
import sys
import urllib.request
from pathlib import Path

BASE_URL = "https://192.168.147.111:8200"
PRIVATE_DIR = Path.home() / ".ssh"
AUTH_FILE = PRIVATE_DIR / "bdc-vault-approle.json"
CA_FILE = PRIVATE_DIR / "nas111-vault-ca.pem"
SECRET_PATH = "/v1/secret/data/mc/project/bdc"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def request(path, opener, payload=None, token=None):
    headers = {"Accept": "application/json"}
    if token:
        headers["X-Vault-Token"] = token
    body = None
    if payload is not None:
        body = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(BASE_URL + path, data=body, headers=headers)
    with opener.open(req, timeout=8) as response:
        return json.load(response)


def main():
    auth = json.loads(AUTH_FILE.read_text(encoding="utf-8"))
    identity = {key: auth.get(key) for key in ("role_id", "secret_id")}
    if not all(isinstance(value, str) and value.strip() for value in identity.values()):
        raise ValueError("invalid local AppRole credentials")
    context = ssl.create_default_context(cafile=str(CA_FILE))
    opener = urllib.request.build_opener(
        urllib.request.ProxyHandler({}),
        urllib.request.HTTPSHandler(context=context),
        NoRedirect(),
    )
    login = request("/v1/auth/approle/login", opener, payload=identity)
    token = login["auth"]["client_token"]
    if not isinstance(token, str) or not token.strip():
        raise ValueError("Vault did not return an AppRole token")
    data = request(SECRET_PATH, opener, token=token)["data"]["data"]
    credentials = {key: data.get(key) for key in ("cf", "mr")}
    if not all(isinstance(value, str) and value.strip() for value in credentials.values()):
        raise ValueError("missing BDC release credentials")
    json.dump({key: value.strip() for key, value in credentials.items()}, sys.stdout)


if __name__ == "__main__":
    try:
        main()
    except Exception:
        print("BDC Vault read failed", file=sys.stderr)
        sys.exit(1)
