# Releasing

Pushing a tag such as `v1.2.3` on `main` tests, builds, signs and publishes that version on GitHub
Releases. The workflow is `.github/workflows/release.yml`.

## One-time setup: the signing key

Android only installs an update if it is signed with the same key as the installed app. **If the key or
its password is lost, nobody can update: they have to uninstall HomeDown and lose their presets.**

Run these in a normal PowerShell window, so the password is never saved in a script or chat.

1. Create the key, outside the repository. `keytool` asks for a new password (use a long one from a
   password manager) and some name fields. The name fields become public, and can be left empty.

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -storetype PKCS12 -keystore "$HOME\homedown-release.jks" -alias homedown -keyalg RSA -keysize 4096 -validity 10000
   ```

   The alias must be `homedown`.

2. Back up `homedown-release.jks` and its password somewhere other than this computer, for example as an
   attachment in the password manager. GitHub never shows a secret again, so it isn't a backup.

3. Add both to the repository's secrets. The second command asks for the password.

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\homedown-release.jks")) | gh secret set KEYSTORE_BASE64 --repo jtayobong/HomeDown
   gh secret set KEYSTORE_PASSWORD --repo jtayobong/HomeDown
   ```

4. Check that both are listed:

   ```powershell
   gh secret list --repo jtayobong/HomeDown
   ```

## Publishing a version

1. Merge everything into `main` and wait for its Build run to pass.
2. Tag it and push the tag:

   ```powershell
   git checkout main
   git pull
   git tag v1.2.3
   git push origin v1.2.3
   ```

3. When the Release run finishes, install the APK from the release on a phone and try it.

Versions are `major.minor.patch`, with minor and patch at most 99. The version comes only from the tag,
so there is nothing to change in the code. Each version must be higher than the last one, or Android
refuses the update.

If a run fails before publishing, fix the cause and use **Re-run failed jobs**. If the fix needs a new
commit, use the next version number instead of moving the tag.
