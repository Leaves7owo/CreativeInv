# 第三方组件声明 / Third-Party Notices

本项目包含或改编了以下第三方成果。各组件仍适用其原始许可证；本项目的 MIT
许可证不改变这些第三方条款。

## Slate / Slate UI (slate-core) 1.1.0

- 使用位置：`src/main/resources/assets/creativeinv/textures/gui/icons.png`
  （与 slate-core-forge-1.20.1-1.1.0 中的 `assets/slate/textures/gui/icons.png`
  文件 SHA-256 完全一致）；界面布局、主题与控件绘制思路参考/改编自 Slate UI；
  字体文件也与 slate-core 相同（字体另按下文 OFL 1.1 授权）。
- 作者：falling_colud
- 项目地址：https://github.com/falling-colud/Slate
- 原 jar 内许可证文件：`LICENSE_slate-core`
- 许可证：MIT License

```
MIT License

Copyright (c) 2026 falling_colud

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Just Enough Items (JEI) 15.75.0

- 使用位置：`src/main/java/dev/timeyea/creativeinv/menu/client/creative/search/SearchQuery.java`
  中的搜索查询词法/语法解析逻辑，改编自 JEI 15.75.0 的 `SearchTokenizer` 与
  `ElementPrefixParser` 基础行为。
- 版权：Copyright (c) mezz（Just Enough Items 作者；精确版权年份与声明见上游仓库的 LICENSE.txt）
- 许可证：MIT License
- 项目地址：https://github.com/mezz/JustEnoughItems

```
MIT License

Copyright (c) mezz

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 字体

以下字体按 SIL Open Font License 1.1 随模组分发，完整许可证文本位于
`src/main/resources/assets/creativeinv/font/`，并打入发布 jar：

- **Monocraft** — Copyright (c) 2022 Idrees Hassan
  (https://github.com/IdreesInc/Monocraft)，许可证文件 `monocraft-ofl.txt`。
- **Pixelify Sans** — Copyright 2021 The Pixelify Sans Project Authors
  (https://github.com/eifetx/Pixelify-Sans)，许可证文件 `pixelify-ofl.txt`。
- **Pixeloid Sans** — Copyright 2020-2022 GGBotNet (https://ggbot.net/fonts/)，
  保留字体名称 “Pixeloid”，许可证文件 `pixeloidsans-ofl.txt`。

## 其他

除上述列出的组件外，本项目未打包 Minecraft、Forge、Creative QuickPick 或
其他模组的代码/资源；`icons.png` 由 `Icons.ATLAS` 引用，其来源见上文的
Slate 条目。如后续发现其他来源的资源，将在本文件补充。
