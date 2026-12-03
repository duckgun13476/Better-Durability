import importlib.util
import io
import json
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "bdc_vault_direct", Path(__file__).with_name("bdc-vault-direct.py")
)
client = importlib.util.module_from_spec(spec)
spec.loader.exec_module(client)


class VaultReaderTest(unittest.TestCase):
    def test_login_and_read_only_bdc_path(self):
        core = {"auth": {"client_token": "temporary"}}
        fields = {"cf": "test-cf", "mr": "test-mr", "unrelated": "excluded"}
        with patch.object(type(client.AUTH_FILE), "read_text", return_value='{"role_id":"r","secret_id":"s"}'), \
                patch.object(client.ssl, "create_default_context", return_value=object()) as tls, \
                patch.object(client.urllib.request, "build_opener", return_value=object()) as opener, \
                patch.object(client, "request", side_effect=[core, {"data": {"data": fields}}]) as request, \
                redirect_stdout(io.StringIO()) as output:
            client.main()
        self.assertEqual(client.AUTH_FILE.name, "bdc-vault-approle.json")
        tls.assert_called_once_with(cafile=str(client.CA_FILE))
        self.assertEqual(json.loads(output.getvalue()), {"cf": "test-cf", "mr": "test-mr"})
        self.assertEqual(request.call_args_list[0].args, ("/v1/auth/approle/login", opener.return_value))
        self.assertEqual(request.call_args_list[0].kwargs, {"payload": {"role_id": "r", "secret_id": "s"}})
        self.assertEqual(request.call_args_list[1].args, ("/v1/secret/data/mc/project/bdc", opener.return_value))
        self.assertEqual(request.call_args_list[1].kwargs, {"token": "temporary"})

    def test_incomplete_identity_never_contacts_vault(self):
        with patch.object(type(client.AUTH_FILE), "read_text", return_value='{"role_id":"r"}'), \
                patch.object(client, "request") as request:
            with self.assertRaises(ValueError):
                client.main()
            request.assert_not_called()

    def test_incomplete_secret_emits_no_credentials(self):
        responses = [{"auth": {"client_token": "temporary"}}, {"data": {"data": {"cf": "test-cf"}}}]
        with patch.object(type(client.AUTH_FILE), "read_text", return_value='{"role_id":"r","secret_id":"s"}'), \
                patch.object(client.ssl, "create_default_context", return_value=object()), \
                patch.object(client.urllib.request, "build_opener"), \
                patch.object(client, "request", side_effect=responses), redirect_stdout(io.StringIO()) as output:
            with self.assertRaises(ValueError):
                client.main()
        self.assertEqual(output.getvalue(), "")

    def test_redirect_is_rejected(self):
        self.assertIsNone(client.NoRedirect().redirect_request(None, None, 307, "", {}, "https://example.invalid"))


if __name__ == "__main__":
    unittest.main()
