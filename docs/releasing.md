# Maintainer release guide

Ordinary pushes to main, release branches and pull requests only build and test. The two publishing workflows skip private repositories. Publishing requires separate, intentional tag pushes to the original public repository.

## Before opening the repository

- Review the Git history, Actions logs, examples, course material and license notices for material that should remain private. Enable private vulnerability reporting when available.
- Verify that the same commit passed **Desktop builds** on Linux x64, Windows x64 and macOS ARM64. Each job launches the application image before packaging it. Test installation and removal on representative machines separately.
- Review access to tags and environments. Configure deployment protection for the `pypi` environment and restrict deployments to `sdk-v*` tags when available.
- Under [PyPI Publishing](https://pypi.org/manage/account/publishing/), add a pending GitHub publisher with project `quartet-studio`, owner `vgharinero`, repository `quartet-studio`, workflow filename `publish-sdk.yml` and environment `pypi`. Do not use a personal API token. A pending publisher does not reserve a project name.

## Desktop releases

Keep the parent and module Maven versions, About dialog, launcher, documentation and changelog in sync. Add bilingual notes in `docs/releases/vX.Y.Z.md`. On the reviewed commit create an annotated tag such as `v0.1.0` and push only that tag. The workflow builds fresh packages, checks their names and signatures, writes SHA256SUMS and creates a **draft**. Verify its notes and files before publishing the draft manually. The signature checks identify file formats and do not authenticate a publisher.

Linux packages target x86-64 systems compatible with the build runner's Debian dependencies. Windows targets x64 and macOS targets Apple Silicon. The internal macOS build number increments the first component by one for jpackage. The displayed version remains the Maven version. Packages are not vendor-signed or notarized.

## Python releases

Set the version in `sdk/python/pyproject.toml` and keep the SDK license copy in sync. Run `python -m build sdk/python --outdir dist/python` and `python -m twine check --strict dist/python/*` in an environment with build and twine installed. Use a fresh output directory. Install the wheel into a clean virtual environment and run the SDK tests.

After confirming the publisher configuration and obtaining release approval, create and push only the annotated SDK tag, for example `sdk-v0.1.0`. This publishes the tested wheel and source archive to **production PyPI** via short-lived OIDC credentials. There is no draft stage. Verify a fresh installation with `python -m pip install quartet-studio==0.1.0` and `python -c "from quartet_studio import Analysis, Program, Type"`. Use a new version for corrections.

After the first successful PyPI publication, confirm that the package page belongs to this project. Add `[![PyPI](https://img.shields.io/pypi/v/quartet-studio)](https://pypi.org/project/quartet-studio/)` to both project READMEs and the SDK README. Replace the preview installation wording with the verified command.
