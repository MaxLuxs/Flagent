# Verify the container image

Release tags from `v0.6.1` sign the GHCR image with Cosign keyless signing. The certificate identity is the `cd_docker` workflow in this repository.

Install [Cosign](https://docs.sigstore.dev/cosign/system_config/installation/), then:

```bash
cosign verify ghcr.io/maxluxs/flagent:v0.6.1 \
  --certificate-identity-regexp 'https://github.com/MaxLuxs/Flagent/.github/workflows/cd_docker.yml@.*' \
  --certificate-oidc-issuer https://token.actions.githubusercontent.com
```

Replace the tag with the release you pulled. The same command is in the GitHub Release notes.

The release also attaches `flagent-sbom.spdx.json`. Tags before `v0.6.1` have no Cosign signature.
