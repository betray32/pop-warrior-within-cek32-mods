<p align="center">
  <img src="https://raw.githubusercontent.com/betray32/pop-warrior-within-cek32-mods/main/launcher/src/main/resources/dev/cek32/popwwlauncher/icon.png" width="128" alt="Two crossed curved daggers">
</p>

<h1 align="center">Prince of Persia: Warrior Within — CEK32 Extras</h1>

<p align="center">
  The improved textures for the
  <a href="https://github.com/betray32/pop-warrior-within-cek32-mods">CEK32 Launcher</a>.<br>
  <b>You do not need to download anything here by hand</b>: the installer does it.
</p>

## Keep this repository private

These files are made from the game's own artwork, which belongs to its owners. They are for personal use, on PCs with
your own copy of the game. Do not make this repository public, and do not share its files.

## What is here

| File | What it is |
|---|---|
| `textures/*.tex` | The improved textures, one file each |
| `textures/files.txt` | The name of the pack, and the parts of the game's archive that it changes |
| `cover.jpg` | The artwork of the launcher's window, if you use your own |

The launcher itself, with all the other fixes, is in the
[public repository](https://github.com/betray32/pop-warrior-within-cek32-mods).

## Install on another PC

You need Windows 10 or 11, the game installed from Steam, and [Git for Windows](https://git-scm.com/download/win).

1. Clone the **public** repository, not this one:

       git clone https://github.com/betray32/pop-warrior-within-cek32-mods.git

2. Double-click **`install.cmd`** in that folder.
3. If Git is not signed in on that PC, the installer asks whether the textures are yours. Answer **Y** and sign in to
   GitHub in the browser, with the account that owns this repository.
4. Answer whether Steam should open the launcher.
5. Confirm the game's folder and press **PLAY**. **Improved textures** is already switched on in the **Mods** tab.

Later, `install.cmd` downloads the textures again only when they have changed here.

**Without Git:** on the PC that has the textures, run `tools\pack-extras.ps1` from the public repository. Put the
`PoPWWExtras.zip` that it makes beside `install.cmd` on the other PC.

## Update the textures

Put the new ones in `textures\local` of the public repository's folder on your PC (Git ignores it) and run:

    powershell -ExecutionPolicy Bypass -File tools\pack-extras.ps1 -Upload

This replaces everything here with a single new commit, so the download stays small. Do not edit the files here,
this page included: the next upload replaces them. This page comes from `tools/extras-readme.md`.

## If something goes wrong

- **The installer says that the account cannot open it:** Git is signed in with another account. Remove `git:https://github.com`
  in Windows' **Credential Manager**, and run `install.cmd` again.
- **The launcher says that the textures are not installed:** run `install.cmd` again.
- **The game needs the space:** the textures take about 850 MB where the game is. Switching **Improved textures** off and
  pressing PLAY gives it back.
