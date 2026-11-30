# Unique Option

*Set it up once. Then just play.*

> This mod was developed with the help of Anthropic's AI assistant "Claude".

## What does this mod do?

Every new instance starts from scratch: the field of view, the GUI scale, the keys you spent an hour setting up. Unique Option carries your own settings into every instance. Set them up once, save them as a profile, and each new instance starts with them.

It is a personal settings mod. It does not ship defaults for a modpack. It applies the settings of the person playing.

- **Profiles** — Save your current options and keybinds as a profile. Create, rename, duplicate and delete profiles, and export one to a single file to import it on another machine.
- **First launch** — In a new instance, your default profile is applied automatically, or you are asked first. You choose which.
- **Keybinds with backup keys** — Set keys the same way as in the normal controls screen. Each key can have backup keys. If the main key conflicts with another mod, the next backup key is tried. If every key conflicts, the key is left unbound.
- **Your own priorities** — Each mod has its own priority, so the mods you care about get their keys first.
- **New mods** — When a mod is added later, Unique Option asks whether to reapply everything or only the new keys. You can make this automatic.
- **Review before applying** — Apply a profile to an existing instance at any time. A difference screen lists each item and lets you untick any of them. The same screen writes your current settings back into a profile.
- **Backups** — Your options file is backed up before every apply, and undo restores the latest backup.
- **Across versions** — Keys of the same mod with the same key ID share one setting across Minecraft versions. You can turn this off for any mod and map old key IDs to new ones.
- **Where your data lives** — Profiles are plain JSON files in a folder of their own inside `.minecraft`, outside any single instance. The folder is created if it does not exist. Nothing is sent over the network.

Open the Unique Option screen from the button on the title screen or in the options screen.

It does not touch your server list, resource packs or worlds, and it does not change anything while you play unless you ask it to.

### For modpack authors

Add Unique Option to your pack and your players stop redoing their settings every time they try a new pack or start a new instance.

- **Players keep their own keys.** Your pack can ship many mods with many default keys. Players who use Unique Option get their own layout, and keys that clash are resolved with their backup keys instead of being left in conflict.
- **No setup on your side.** There is nothing to configure in your pack, no dependencies, and it is not needed on the server.
- **Players stay in control.** They can apply their profile, decline it, or decide later. Nothing is sent over the network.
- **Free to include.** MIT licensed. You do not need to ask for permission to put it in a pack.
- **Your pack's defaults still work.** Players without a profile get your settings as they are.

## Requirements

- Minecraft: 1.20.1
- ModLoader: Forge 47+
- Dependencies: none
- Support for more Minecraft versions and loaders is planned.

## Installation

1. Install Forge.
2. Place this mod's jar file into your `mods` folder.

## Known Limitations

- This is an alpha version. Features and the profile file format may change.
- Only the options file and keybinds are covered. Settings files of other mods are not.
- Keybinds are applied after all mods have registered their keys, so they take effect once the game has finished loading.
- Keys of mods that do not follow the usual naming are placed in an Other group, and you can correct them by hand.
- Running next to other settings mods is possible, but if two of them apply settings at the same time, the one that runs last wins.

Bug reports and suggestions: [GitHub Issues](https://github.com/yuhhamu/UniqueOption/issues)

## Credits

- Developed by yuhhamu

## License

This mod is licensed under MIT. See [LICENSE](https://github.com/yuhhamu/UniqueOption/blob/main/LICENSE).

Copyright (c) 2026 yuhhamu

---

# Unique Option

*設定は一度だけ。あとはプレイするだけ。*

> 本MODの開発にはAnthropicのAIアシスタント「Claude」を活用しています。

## これは何をするMODですか?

新しいインスタンスを作るたびに、視野角もGUIの大きさも、1時間かけて決めたキー配置も、最初からやり直しになります。Unique Optionは、あなた自身の設定をすべてのインスタンスへ持ち運びます。一度整えてプロファイルとして保存すれば、新しいインスタンスは最初からその状態で始まります。

これは個人用の設定MODです。Modpack作者向けの既定値を配るものではなく、遊ぶ人の設定を適用します。

- **プロファイル** — 現在の設定とキーバインドをプロファイルとして保存します。作成・名前の変更・複製・削除ができ、1つのファイルに書き出して別のPCで読み込めます。
- **初回起動** — 新しいインスタンスでは、既定のプロファイルを自動で適用するか、先に確認します。どちらにするかは選べます。
- **予備キーつきのキーバインド** — 通常の操作設定と同じやり方でキーを決めます。キーごとに予備のキーを持てます。本キーが他のModと競合したら、次の予備キーを試します。すべて競合したら、未割り当てにします。
- **自分の優先順位** — Modごとに優先順位を決められるので、大事なModのキーから先に割り当てられます。
- **新しいModの追加** — 後からModを足したときは、全体を再適用するか、新しいキーだけを適用するかを聞きます。自動にもできます。
- **適用前の確認** — 既存のインスタンスにも、いつでもプロファイルを適用できます。差分画面に項目が並び、不要な項目のチェックを外せます。同じ画面で、現在の設定をプロファイルへ書き戻せます。
- **バックアップ** — 適用の前に必ずoptions.txtをバックアップします。元に戻すと、最新のバックアップに戻ります。
- **バージョンをまたぐ共通化** — 同じModの同じキーIDは、Minecraftのバージョンをまたいで1つの設定を共有します。Modごとにオフにでき、古いキーIDと新しいキーIDを対応づけることもできます。
- **データの保存場所** — プロファイルは普通のJSONファイルで、`.minecraft`の中に作る専用のフォルダに保存します。特定のインスタンスの中ではありません。フォルダが無ければ自動で作ります。通信は一切しません。

Unique Optionの画面は、タイトル画面と設定画面のボタンから開きます。

サーバー一覧、リソースパック、ワールドには触れません。あなたが指示しない限り、プレイ中に何も変更しません。

### Modpack作者の方へ

Unique Optionをパックに入れておくと、プレイヤーは別のパックを試すたび、新しいインスタンスを作るたびに設定をやり直さずに済みます。

- **プレイヤーは自分のキーで遊べます。** パックに多くのModと多くの既定キーが入っていても、Unique Optionを使うプレイヤーは自分のキー配置になります。キーが競合しても、予備キーで解決され、競合したまま残りません。
- **作者側の設定は不要です。** パックの中で設定するものはなく、依存Modもなく、サーバーにも要りません。
- **プレイヤーが選べます。** 自分のプロファイルを適用するか、適用しないか、あとで決めるかを選べます。通信は一切しません。
- **自由に同梱できます。** MITライセンスです。パックに入れるのに許可は要りません。
- **パックの既定値はそのまま動きます。** プロファイルを持たないプレイヤーには、作者の設定がそのまま適用されます。

## 必要なもの

- Minecraft: 1.20.1
- ModLoader: Forge 47 以降
- 依存Mod: なし
- 対応するMinecraftのバージョンとローダーは今後増やしていく予定です。

## 導入方法

1. Forgeを導入する。
2. 本MODの jar ファイルを`mods`フォルダに配置する。

## 既知の制限

- alpha版です。仕様やプロファイルのファイル形式が変わる可能性があります。
- 対象はoptions.txtとキーバインドだけです。他のModの設定ファイルは対象外です。
- キーバインドは、すべてのModがキーを登録した後に適用するため、ゲームの起動が終わってから反映されます。
- 一般的な命名に従わないModのキーは、その他のグループに入ります。手動で直せます。
- 他の設定Modと併用はできますが、複数が同時に設定を適用する場合は、最後に動いたものが残ります。

不具合報告・要望: [GitHub Issues](https://github.com/yuhhamu/UniqueOption/issues)

## クレジット

- 開発: yuhhamu

## ライセンス

本MODは MIT ライセンスの下で公開されています。詳細は [LICENSE](https://github.com/yuhhamu/UniqueOption/blob/main/LICENSE) を参照してください。

Copyright (c) 2026 yuhhamu
