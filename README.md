# HomeDown

HomeDown saves presets for the animation settings in Samsung's **Home Up** (a Good Lock module) and
applies them for you.

Home Up lets you tune how apps open and how the Home gesture feels, but it can't save your settings.
Copying someone else's setup by hand means setting up to 22 sliders and 10 curves. HomeDown does it
in one go, usually in less than 30 seconds.

**[Download the latest version](../../releases/latest)**

<p>
  <img src="docs/images/presets.png" width="250" alt="HomeDown's main screen, with a setup card and the built-in Home gesture and App open presets">
  <img src="docs/images/editor.png" width="250" alt="The preset editor, with sliders for how the icon moves">
  <img src="docs/images/curve.png" width="250" alt="The curve editor, with a graph and a slider for each point">
</p>

## What it can do

- **Home gesture animation tuning:** Simple tuning and Advanced tuning.
- **App open animation tuning:** Advanced tuning.
- Start from a built-in preset: **Pixel Android 17**, **ColorOS 16 hybrid**, **HyperOS**, **Huawei** or **Snappy**.
  You can edit them and reset them to the original.
- Go back to One UI's defaults with **Stock**.
- Create and edit your own presets, including the interpolator curves.
- Export presets to an XML file and import ones that others share.

## What you need

- A Samsung phone with **One UI 8 or later**
- **Home Up**, from Good Lock or the Galaxy Store, turned on along with its Gesture settings
- **Swipe gestures** for navigation, not buttons: Home Up's animation tuning only works with them

So far HomeDown has only been tested on One UI 9, on a Galaxy S25 Ultra with Home Up 18.0.00.42. One UI 8
should work but is untested. If you try it, please [say how it went](../../issues).

## Install

1. On your phone, download the `.apk` file from the [latest release](../../releases/latest) and open it.
   Android may ask you to allow installs from your browser.
2. Open HomeDown, tap **Set up** and follow the steps to turn on its accessibility service.

### If Android blocks the service

Android restricts apps that weren't installed from an app store. HomeDown may look greyed out, or you may
see "App was denied access". To allow it:

1. Tap HomeDown in Accessibility settings once, then close the message.
2. Open HomeDown's app info.
3. Tap **⋮** in the top corner, then **Allow restricted settings**. This button only appears after step 1.
4. Turn on the service again.

### Updating

Install the new version over the old one. Your presets are kept. Uninstalling HomeDown deletes them, so
export them first.

If HomeDown says it isn't running after an update, turn its service off and on again in Accessibility settings.

## Apply a preset

1. **Note your current Home Up settings first.** HomeDown can't read them into a preset or undo a change.
2. Tap a preset, then **Apply**.
3. HomeDown opens Home Up and changes the settings while you watch. Touches are blocked meanwhile. To stop,
   tap **Cancel** at the top of the screen.

If you stop partway, some settings will already have changed. Apply a preset again to fix that.

Applying a Home gesture preset turns off **Home gesture vibration**. Home Up does this itself whenever that
tuning is on.

## Share presets

**Export presets** saves all your presets, including built-in ones you edited, to one XML file. To export just one, tap it and choose **Export**.
**Import presets** adds the ones in a file to your list and never replaces a preset you already have.

## Privacy

Home Up has no other way for an app to change these settings, so HomeDown uses an accessibility service to
tap and drag for you. Android warns that such a service can read everything on the screen. HomeDown's is
limited:

- It only reads Home Up and ignores your other apps.
- It does nothing until you apply a preset.
- The app has no internet permission, so it can't send anything anywhere.

## Known limits

- App open's **Simple tuning** speed dial and **Blur animation tuning** aren't supported.
- Home Up's ready-made Home gesture styles (Classic, Elegance, Dynamic and Sweet) aren't included. Pick them in
  Home Up itself.
- The built-in presets imitate other systems as closely as Home Up's settings allow. They aren't exact copies.
- An update to Home Up can change its screens and stop HomeDown from working until it's updated too.

## Credits

The **Snappy** preset comes from [a post on r/oneui](https://www.reddit.com/r/oneui/comments/1roxgtp/custom_oneui_8_animations_for_a_snappier_but/).

## Build it yourself

The One UI libraries come from GitHub Packages, which needs a token even for public packages. Create a
classic personal access token with the `read:packages` scope and add it to `~/.gradle/gradle.properties`:

```properties
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_TOKEN
```

Then build and test:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

Debug builds install alongside the released app.

- [DECISIONS.md](DECISIONS.md): why things are built the way they are
- [PARKED.md](PARKED.md): ideas on hold
- [docs/HOME_UP_MAP.md](docs/HOME_UP_MAP.md): Home Up's screens and value ranges
- [docs/RELEASING.md](docs/RELEASING.md): how releases are made

## Credits

The One UI look comes from [oneui-design](https://github.com/tribalfs/oneui-design) and
[SESL](https://github.com/tribalfs/sesl-androidx).

HomeDown is an independent project. It isn't made, endorsed or supported by Samsung. Samsung, One UI, Good
Lock and Home Up are Samsung's names.

## License

HomeDown is available under the [MIT License](LICENSE).
