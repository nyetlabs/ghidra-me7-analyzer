# Releasing

The Ghidra extension version comes from git tags only (`git describe`):
`vX.Y.Z` gives `X.Y.Z`, later commits add `-N-gHASH`, and uncommitted changes
add `-dirty`. Do not edit that version by hand. `make version` prints the
current one.

The Python package version in `tools/me7tools/pyproject.toml` stays `0.1.0`.
It is not the release version. The zip name, the extension description, the
jar manifest, and the analyzer log line use `git describe`.

Tag `vX.Y.Z` for a release and `vX.Y.Z-rcN` for a prerelease. Bump Z for
fixes and needle corrections, Y for new needles, scripts, or analyzer
features, and X for incompatible changes to `me7-core.yaml` fields or symbol
names.

Ghidra only installs an extension built for its own version, so each release
has one zip per Ghidra version in the `.github/workflows/build.yml` matrix:

- 12.1.2 and 12.1.4 on JDK 21
- 12.2 on JDK 25

The Makefile default, used when `GHIDRA_VERSION` is unset, is 12.1.2.

Release notes come from [git-cliff](https://git-cliff.org/) (`cliff.toml`),
grouped by commit prefix:

- `feat:` / `add:`
- `fix:`
- `needle:` / `pattern:` (signatures)
- `docs:`
- `refactor:`
- `chore:` / `ci:` / `build:` / `test:`
- `chore(deps):` and Dependabot bumps are a Dependencies group

`make changelog` previews unreleased notes. `build.yml` runs
`make test extension` on every push and PR and uploads the zips. `release.yml`
runs on `v*` tags and publishes a GitHub release.
