#!/bin/bash
cd "$(dirname "$0")" || exit 1
source ~/workspace/toolchains/env.sh
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv6Addresses=true -Djava.net.preferIPv4Stack=false -Djdk.http.auth.tunneling.disabledSchemes= -Djdk.http.auth.proxying.disabledSchemes= -Djavax.net.ssl.trustStore=$HOME/workspace/toolchains/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
# Parse proxy from env without printing credentials
read -r PHOST PPORT PUSER PPASS <<<"$(python3 - <<'PY'
import os, urllib.parse
u = urllib.parse.urlparse(os.environ.get('https_proxy') or os.environ.get('HTTPS_PROXY') or '')
print(u.hostname or '', u.port or '', urllib.parse.unquote(u.username or ''), urllib.parse.unquote(u.password or ''))
PY
)"
ARGS=()
if [ -n "$PHOST" ]; then
  for s in http https; do
    ARGS+=("-D$s.proxyHost=$PHOST" "-D$s.proxyPort=$PPORT" "-D$s.nonProxyHosts=localhost|127.0.0.1|[::1]")
    if [ -n "$PUSER" ]; then ARGS+=("-D$s.proxyUser=$PUSER" "-D$s.proxyPassword=$PPASS"); fi
  done
fi
exec gradle -I ~/workspace/toolchains/proxy.init.gradle "${ARGS[@]}" "$@"
