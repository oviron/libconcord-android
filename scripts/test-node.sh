#!/usr/bin/env bash
# The far side of NodeTest: an Xray server with two XHTTP nodes, one under TLS
# and one under REALITY, and a web server. It leaves both running.
#
#   test-node.sh DIR [HOST]
#
# The web server, on port 8080, gives the page the nodes lead to and the
# profile that names them at HOST: 10.0.2.2, as an emulator sees this machine,
# unless said. XRAY names an Xray to run in place of the one it downloads.
set -euo pipefail

dir=$1
host=${2:-10.0.2.2}
version=v26.12.31
sha256=0bbcb82064445b3bac014f36769a5edb0450572648663980b37348c4ecd2b6dd

mkdir -p "$dir/web"
cd "$dir"
if [ -z "${XRAY:-}" ]; then
  curl -fsSL --retry 3 -o xray.zip \
    "https://github.com/XTLS/Xray-core/releases/download/$version/Xray-linux-64.zip"
  echo "$sha256  xray.zip" | sha256sum -c -
  unzip -oq xray.zip xray
  XRAY=$PWD/xray
fi

openssl req -x509 -newkey ec -pkeyopt ec_paramgen_curve:prime256v1 -nodes -days 2 \
  -subj /CN=node.test -addext subjectAltName=DNS:node.test -keyout key.pem -out cert.pem 2>/dev/null
uuid=$("$XRAY" uuid)
keys=$("$XRAY" x25519)
private=$(sed -n 's/^Private *[Kk]ey: *//p' <<<"$keys")
public=$(sed -n 's/^\(Password\|Public *[Kk]ey\)[^:]*: *//p' <<<"$keys")
[ -n "$private" ] && [ -n "$public" ] || { echo "no keys in the output of xray x25519" >&2; exit 1; }

# Every name leads to the web server. The TLS node is the cover site of the
# REALITY one, which needs one with TLS 1.3 and HTTP/2.
cat >xray.json <<JSON
{
  "log": {"loglevel": "info"},
  "inbounds": [
    {
      "port": 8443, "protocol": "vless",
      "settings": {"clients": [{"id": "$uuid"}], "decryption": "none"},
      "streamSettings": {
        "network": "xhttp", "security": "tls",
        "tlsSettings": {"alpn": ["h2"], "certificates": [{"certificateFile": "$PWD/cert.pem", "keyFile": "$PWD/key.pem"}]},
        "xhttpSettings": {"path": "/xh"}
      }
    },
    {
      "port": 9443, "protocol": "vless",
      "settings": {"clients": [{"id": "$uuid"}], "decryption": "none"},
      "streamSettings": {
        "network": "xhttp", "security": "reality",
        "realitySettings": {
          "target": "127.0.0.1:8443", "serverNames": ["node.test"],
          "privateKey": "$private", "shortIds": ["01"]
        },
        "xhttpSettings": {"path": "/xh"}
      }
    }
  ],
  "outbounds": [{
    "protocol": "freedom",
    "settings": {"redirect": "127.0.0.1:8080", "finalRules": [{"action": "allow"}]}
  }]
}
JSON

cat >web/config.yaml <<YAML
mixed-port: 7890
dns:
  enable: true
  enhanced-mode: fake-ip
  fake-ip-range: 198.18.0.1/16
  nameserver: [127.0.0.1]
proxies:
  - name: TLS
    type: vless
    server: $host
    port: 8443
    uuid: $uuid
    tls: true
    servername: node.test
    skip-cert-verify: true
    client-fingerprint: chrome
    alpn: [h2]
    network: xhttp
    xhttp-opts: {path: /xh, mode: auto}
  - name: REALITY
    type: vless
    server: $host
    port: 9443
    uuid: $uuid
    tls: true
    servername: node.test
    client-fingerprint: chrome
    reality-opts: {public-key: $public, short-id: "01"}
    network: xhttp
    xhttp-opts: {path: /xh, mode: auto}
rules:
  - DOMAIN,tls.test,TLS
  - DOMAIN,reality.test,REALITY
  - MATCH,REJECT
YAML
# Without pipefail: head ends yes.
(set +o pipefail; yes concord | head -c 8000000 >web/page)

nohup "$XRAY" run -config xray.json >xray.log 2>&1 &
nohup python3 -m http.server 8080 --directory web >web.log 2>&1 &
for port in 8080 8443 9443; do
  for try in {1..50}; do
    (: <"/dev/tcp/127.0.0.1/$port") 2>/dev/null && continue 2
    sleep 0.2
  done
  echo "nothing listens on $port after $try tries" >&2
  cat xray.log web.log >&2
  exit 1
done
