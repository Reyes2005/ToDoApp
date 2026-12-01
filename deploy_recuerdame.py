#!/usr/bin/env python3
"""Script de compilación y despliegue automático de RecuerdaME hacia delraf.net.

Sincroniza:
1. Metadatos (update.json, changelog.md y opcionalmente motd.json) y APK local en Mi_web
2. Commit y push en el repositorio local Mi_web para mantener GitHub al día
3. git pull + subida del binario .apk + verificación sha256sum por SSH/SCP en delraf.net
4. Verificación HTTPS en vivo sobre https://delraf.net/apps/recuerdame/
"""

from __future__ import annotations

import argparse
import datetime
import hashlib
import json
import os
import re
import shutil
import stat
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

APP_ROOT = Path(__file__).resolve().parent
DEFAULT_ENV_FILE = APP_ROOT / ".env.deploy"
DEFAULT_GRADLE_FILE = APP_ROOT / "app" / "build.gradle.kts"
DEFAULT_CHANGELOG_FILE = APP_ROOT / "docs" / "usuario" / "CHANGELOG.md"
VALID_MOTD_TYPES = {"info", "tip", "warning", "celebration"}


def load_env_file(env_path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not env_path.exists():
        return values

    for raw_line in env_path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, val = line.split("=", 1)
        key = key.strip()
        val = val.strip()
        if (val.startswith('"') and val.endswith('"')) or (val.startswith("'") and val.endswith("'")):
            val = val[1:-1]
        values[key] = val
    return values


def read_gradle_version(gradle_file: Path) -> tuple[int, str]:
    content = gradle_file.read_text(encoding="utf-8")
    code_match = re.search(r"versionCode\s*=\s*(\d+)", content)
    name_match = re.search(r'versionName\s*=\s*"([^"]+)"', content)
    if not code_match or not name_match:
        raise RuntimeError(f"No se pudo leer versionCode / versionName desde {gradle_file}")
    return int(code_match.group(1)), name_match.group(1).strip()


def sha256_file(file_path: Path) -> str:
    hasher = hashlib.sha256()
    with file_path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            hasher.update(chunk)
    return hasher.hexdigest().lower()


def run_cmd(cmd: list[str], cwd: Path | None = None, env: dict[str, str] | None = None, check: bool = True) -> subprocess.CompletedProcess:
    proc = subprocess.run(
        cmd,
        cwd=str(cwd) if cwd else None,
        env=env,
        text=True,
        encoding="utf-8",
        errors="replace",
        capture_output=True,
    )
    if check and proc.returncode != 0:
        raise RuntimeError(
            f"Error ejecutando {' '.join(cmd)} (código {proc.returncode}):\n"
            f"STDOUT:\n{proc.stdout}\nSTDERR:\n{proc.stderr}"
        )
    return proc


def create_askpass_script(tmp_dir: Path, password: str) -> Path:
    if os.name == "nt":
        script = tmp_dir / "askpass.cmd"
        script.write_text("@echo off\necho %DELRAF_DEPLOY_PASS%\n", encoding="ascii")
    else:
        script = tmp_dir / "askpass.sh"
        script.write_text("#!/bin/sh\nprintf '%s\\n' \"$DELRAF_DEPLOY_PASS\"\n", encoding="utf-8")
        script.chmod(script.stat().st_mode | stat.S_IXUSR)
    return script


def ssh_env(password: str, askpass_path: Path) -> dict[str, str]:
    env = os.environ.copy()
    env["DELRAF_DEPLOY_PASS"] = password
    env["SSH_ASKPASS"] = str(askpass_path)
    env["SSH_ASKPASS_REQUIRE"] = "force"
    env["DISPLAY"] = env.get("DISPLAY", "1")
    return env


def resolve_apk_path(version_name: str, explicit_apk: str | None, do_build: bool) -> Path:
    expected_root_apk = APP_ROOT / f"RecuerdaME-v{version_name}.apk"
    release_apk = APP_ROOT / "app" / "build" / "outputs" / "apk" / "release" / "app-release.apk"

    if do_build:
        print("[1/6] Compilando APK release con Gradle (assembleRelease)...")
        gradlew = APP_ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
        proc = subprocess.run([str(gradlew), "assembleRelease"], cwd=str(APP_ROOT))
        if proc.returncode != 0:
            raise RuntimeError(f"Gradle assembleRelease falló con código {proc.returncode}")
        if not release_apk.exists():
            raise FileNotFoundError(f"No se generó {release_apk}")
        shutil.copy2(release_apk, expected_root_apk)
        print(f"      APK compilado y copiado a {expected_root_apk}")
        return expected_root_apk

    if explicit_apk:
        candidate = Path(explicit_apk).expanduser().resolve()
        if not candidate.exists():
            raise FileNotFoundError(f"No existe el APK indicado: {candidate}")
        return candidate

    if expected_root_apk.exists():
        return expected_root_apk
    if release_apk.exists():
        shutil.copy2(release_apk, expected_root_apk)
        return expected_root_apk

    raise FileNotFoundError(
        f"No se encontró {expected_root_apk.name} ni {release_apk}. "
        f"Ejecuta con --build para compilarlo o indica --apk <ruta>."
    )


def verify_https_endpoints(base_url: str, apk_filename: str, expected_code: int, expected_name: str, expected_sha: str, expected_size: int) -> None:
    update_url = f"{base_url}/update.json"
    changelog_url = f"{base_url}/changelog.md"
    motd_url = f"{base_url}/motd.json"
    apk_url = f"{base_url}/releases/{apk_filename}"

    with urllib.request.urlopen(urllib.request.Request(update_url, headers={"User-Agent": "RecuerdaME-Deploy/1.0"}), timeout=20) as resp:
        if resp.status != 200:
            raise RuntimeError(f"{update_url} respondió HTTP {resp.status}")
        data = json.loads(resp.read().decode("utf-8"))
        if data.get("latestVersionCode") != expected_code or data.get("latestVersionName") != expected_name or data.get("sha256") != expected_sha:
            raise RuntimeError(f"update.json remoto no coincide con la release esperada: {data}")

    with urllib.request.urlopen(urllib.request.Request(changelog_url, headers={"User-Agent": "RecuerdaME-Deploy/1.0"}), timeout=20) as resp:
        if resp.status != 200:
            raise RuntimeError(f"{changelog_url} respondió HTTP {resp.status}")
        md_text = resp.read().decode("utf-8")
        if expected_name not in md_text:
            raise RuntimeError(f"changelog.md remoto no contiene la versión {expected_name}")

    with urllib.request.urlopen(urllib.request.Request(motd_url, headers={"User-Agent": "RecuerdaME-Deploy/1.0"}), timeout=20) as resp:
        if resp.status != 200:
            raise RuntimeError(f"{motd_url} respondió HTTP {resp.status}")

    head_req = urllib.request.Request(apk_url, method="HEAD", headers={"User-Agent": "RecuerdaME-Deploy/1.0"})
    with urllib.request.urlopen(head_req, timeout=20) as resp:
        if resp.status != 200:
            raise RuntimeError(f"{apk_url} HEAD respondió HTTP {resp.status}")
        remote_len = int(resp.headers.get("Content-Length", "0"))
        if remote_len != expected_size:
            raise RuntimeError(f"Content-Length de {apk_url} ({remote_len}) != tamaño local ({expected_size})")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Publica y despliega actualizaciones de RecuerdaME en delraf.net")
    parser.add_argument("--env-file", default=str(DEFAULT_ENV_FILE), help="Ruta al archivo .env.deploy")
    parser.add_argument("--build", action="store_true", help="Compila app-release.apk con Gradle antes de desplegar")
    parser.add_argument("--apk", help="Ruta explícita al .apk a publicar")
    parser.add_argument("--code", type=int, help="Override de latestVersionCode (por defecto se lee de build.gradle.kts)")
    parser.add_argument("--name", help="Override de latestVersionName (por defecto se lee de build.gradle.kts)")
    parser.add_argument("--min-code", type=int, help="Valor para minSupportedVersionCode (por defecto conserva el actual o 1)")
    parser.add_argument("--mandatory", choices=["true", "false"], help="Establecer isMandatory true/false")
    parser.add_argument("--disable", action="store_true", help="Deshabilita temporalmente update.json (enabled=false)")
    parser.add_argument("--disabled-message", default="", help="Mensaje cuando --disable está activo")
    parser.add_argument("--release-date", default=datetime.date.today().isoformat(), help="Fecha YYYY-MM-DD para releaseDate")
    parser.add_argument("--motd-id", help="Actualiza id de motd.json")
    parser.add_argument("--motd-title", help="Actualiza title de motd.json")
    parser.add_argument("--motd-message", help="Actualiza message de motd.json")
    parser.add_argument("--motd-type", choices=sorted(VALID_MOTD_TYPES), help="Actualiza type de motd.json")
    parser.add_argument("--disable-motd", action="store_true", help="Establece motd.json enabled=false")
    parser.add_argument("--enable-motd", action="store_true", help="Establece motd.json enabled=true")
    parser.add_argument("--skip-tests", action="store_true", help="Omite ejecutar npm test en Mi_web")
    parser.add_argument("--no-git", action="store_true", help="No hace commit/push en Mi_web; sube los archivos directamente por SCP")
    parser.add_argument("--dry-run", action="store_true", help="Prepara archivos locales en Mi_web sin hacer push ni tocar el servidor")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    env_cfg = load_env_file(Path(args.env_file))

    deploy_host = env_cfg.get("DEPLOY_HOST") or os.environ.get("DEPLOY_HOST", "delraf.net")
    deploy_user = env_cfg.get("DEPLOY_USER") or os.environ.get("DEPLOY_USER", "ubuntu")
    deploy_port = env_cfg.get("DEPLOY_PORT") or os.environ.get("DEPLOY_PORT", "22")
    deploy_password = env_cfg.get("DEPLOY_PASSWORD") or os.environ.get("DEPLOY_PASSWORD", "")
    remote_repo_dir = (env_cfg.get("REMOTE_REPO_DIR") or os.environ.get("REMOTE_REPO_DIR", "/home/ubuntu/web")).rstrip("/")
    remote_app_dir = (env_cfg.get("REMOTE_APP_DIR") or f"{remote_repo_dir}/public/apps/recuerdame").rstrip("/")
    base_url = (env_cfg.get("BASE_SERVER_URL") or "https://delraf.net/apps/recuerdame").rstrip("/")
    local_web_repo_raw = env_cfg.get("LOCAL_WEB_REPO") or os.environ.get("LOCAL_WEB_REPO", "")

    if not local_web_repo_raw:
        raise RuntimeError("Falta LOCAL_WEB_REPO en .env.deploy")
    local_web_repo = Path(local_web_repo_raw).expanduser().resolve()
    if not local_web_repo.exists():
        raise FileNotFoundError(f"No se encontró el repositorio web local: {local_web_repo}")

    gradle_code, gradle_name = read_gradle_version(DEFAULT_GRADLE_FILE)
    version_code = args.code if args.code is not None else gradle_code
    version_name = args.name.strip() if args.name else gradle_name
    apk_filename = f"RecuerdaME-v{version_name}.apk"

    apk_path = resolve_apk_path(version_name, args.apk, args.build)
    apk_sha256 = sha256_file(apk_path)
    apk_size = apk_path.stat().st_size

    print(f"[2/6] Preparando RecuerdaME v{version_name} (versionCode={version_code})")
    print(f"      APK fuente : {apk_path}")
    print(f"      Tamaño     : {apk_size} bytes")
    print(f"      SHA-256    : {apk_sha256}")

    web_app_dir = local_web_repo / "public" / "apps" / "recuerdame"
    web_releases_dir = web_app_dir / "releases"
    web_releases_dir.mkdir(parents=True, exist_ok=True)

    staged_apk_path = web_releases_dir / apk_filename
    if apk_path.resolve() != staged_apk_path.resolve():
        shutil.copy2(apk_path, staged_apk_path)

    update_json_path = web_app_dir / "update.json"
    prev_update: dict = {}
    if update_json_path.exists():
        try:
            prev_update = json.loads(update_json_path.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            prev_update = {}

    is_mandatory = (
        args.mandatory == "true"
        if args.mandatory is not None
        else bool(prev_update.get("isMandatory", False))
    )
    min_supported = (
        args.min_code
        if args.min_code is not None
        else int(prev_update.get("minSupportedVersionCode", 1))
    )

    update_payload = {
        "enabled": not args.disable,
        "disabledMessage": args.disabled_message if args.disable else "",
        "latestVersionCode": version_code,
        "latestVersionName": version_name,
        "minSupportedVersionCode": min_supported,
        "apkUrl": f"{base_url}/releases/{apk_filename}",
        "sha256": apk_sha256,
        "changelogUrl": f"{base_url}/changelog.md",
        "releaseDate": args.release_date,
        "isMandatory": is_mandatory,
    }
    update_json_path.write_text(json.dumps(update_payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    changelog_dest = web_app_dir / "changelog.md"
    if not DEFAULT_CHANGELOG_FILE.exists():
        raise FileNotFoundError(f"No se encontró el changelog fuente: {DEFAULT_CHANGELOG_FILE}")
    changelog_content = DEFAULT_CHANGELOG_FILE.read_text(encoding="utf-8").replace("\r\n", "\n")
    changelog_dest.write_text(changelog_content, encoding="utf-8")

    motd_path = web_app_dir / "motd.json"
    if any([args.motd_id, args.motd_title, args.motd_message, args.motd_type, args.disable_motd, args.enable_motd]):
        motd_data = json.loads(motd_path.read_text(encoding="utf-8")) if motd_path.exists() else {}
        if args.motd_id:
            motd_data["id"] = args.motd_id
        if args.motd_title:
            motd_data["title"] = args.motd_title
        if args.motd_message:
            motd_data["message"] = args.motd_message
        if args.motd_type:
            motd_data["type"] = args.motd_type
        if args.disable_motd:
            motd_data["enabled"] = False
        elif args.enable_motd:
            motd_data["enabled"] = True
        motd_data["updatedAt"] = datetime.datetime.now(datetime.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")
        motd_path.write_text(json.dumps(motd_data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    print(f"      Sincronizado en {web_app_dir}")

    if args.dry_run:
        print("[DRY-RUN] Archivos preparados localmente sin pruebas, commit ni despliegue remoto.")
        return 0

    if not args.skip_tests:
        print("[3/6] Ejecutando suite de pruebas en Mi_web (npm test)...")
        npm_bin = "npm.cmd" if os.name == "nt" else "npm"
        run_cmd([npm_bin, "test"], cwd=local_web_repo)
        print("      Todas las pruebas unitarias pasaron correctamente.")

    if not args.no_git:
        print("[4/6] Sincronizando cambios en GitHub (Mi_web)...")
        run_cmd(["git", "add", "public/apps/recuerdame/"], cwd=local_web_repo)
        diff_check = run_cmd(["git", "diff", "--cached", "--quiet"], cwd=local_web_repo, check=False)
        if diff_check.returncode != 0:
            commit_msg = f"release(recuerdame): publish v{version_name} (versionCode {version_code})"
            run_cmd(["git", "commit", "-m", commit_msg], cwd=local_web_repo)
            run_cmd(["git", "push", "origin", "master"], cwd=local_web_repo)
            print(f"      Commit y push completados: {commit_msg}")
        else:
            print("      Sin cambios pendientes en public/apps/recuerdame/ para commitear.")
            run_cmd(["git", "push", "origin", "master"], cwd=local_web_repo)
    else:
        print("[4/6] Omitiendo Git (--no-git); se subirán metadatos y APK directo por SCP.")

    if not deploy_password:
        raise RuntimeError("DEPLOY_PASSWORD está vacío en .env.deploy; no se puede conectar por SSH/SCP.")

    remote_target = f"{deploy_user}@{deploy_host}"
    with tempfile.TemporaryDirectory() as tmp_dir_str:
        askpass = create_askpass_script(Path(tmp_dir_str), deploy_password)
        env = ssh_env(deploy_password, askpass)
        ssh_base = ["ssh", "-p", str(deploy_port), "-o", "StrictHostKeyChecking=no", "-o", "PubkeyAuthentication=no", remote_target]
        scp_base = ["scp", "-P", str(deploy_port), "-o", "StrictHostKeyChecking=no", "-o", "PubkeyAuthentication=no"]

        print(f"[5/6] Desplegando en {remote_target}:{remote_app_dir} ...")
        if args.no_git:
            run_cmd(ssh_base + [f"mkdir -p {remote_app_dir}/releases"], env=env)
            run_cmd(scp_base + [str(update_json_path), str(changelog_dest), str(motd_path), f"{remote_target}:{remote_app_dir}/"], env=env)
        else:
            run_cmd(ssh_base + [f"set -e && cd {remote_repo_dir} && git pull --ff-only origin master && mkdir -p {remote_app_dir}/releases"], env=env)

        run_cmd(scp_base + [str(staged_apk_path), f"{remote_target}:{remote_app_dir}/releases/{apk_filename}"], env=env)

        remote_verify_cmd = (
            f"chmod 644 {remote_app_dir}/releases/{apk_filename} && "
            f"sha256sum {remote_app_dir}/releases/{apk_filename}"
        )
        hash_proc = run_cmd(ssh_base + [remote_verify_cmd], env=env)
        remote_sha = hash_proc.stdout.strip().split()[0].lower()
        if remote_sha != apk_sha256:
            raise RuntimeError(f"Mismatch de SHA-256 en servidor: {remote_sha} != {apk_sha256}")
        print(f"      APK subido y SHA-256 remoto verificado ({remote_sha}).")

    print(f"[6/6] Verificando endpoints HTTPS en vivo ({base_url}/)...")
    verify_https_endpoints(base_url, apk_filename, version_code, version_name, apk_sha256, apk_size)
    print(f"Despliegue exitoso: RecuerdaME v{version_name} (code {version_code}) ya está disponible en producción.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)
