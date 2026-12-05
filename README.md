# Valen

![Screenshot](docs/screenshot.png)

## Introduction

Another one of those "I'm bored, let's see what we can do" projects.

As a big fan of DOOM Eternal, I wanted to see if I could read a couple of files here and there, just to see what's up.
It appears there are already a couple of tools like that, but I wanted to do it for myself. See what I can find...

What happened next was a classic case of scope creep. This project basically taught me reverse engineering properly; I
learned how game engines work, how video games are generally constructed, and much more.

So after some abstractions and wild ideas here and there, a simple extractor turned into a game extraction framework.
DOOM Eternal is just the first step...

## What does it do?

Right now, most of what is needed for general game support is available.

* A general UI to select a game and a subsection (maps, archives, etc.)
* A file browser, with search functionality and filtering between different types
* Bulk export functionality
* Abstractions for textures, models, materials, skeletons, animations, scenes, audio...
* Exporting to several different formats
    * Textures: DDS (including all mipmaps) and PNG (with "blue" normals, and a selectable compression level)
    * Models: GLTF, either split or in a single GLB file, or CAST
    * Materials: GLTF, applied to a UV sphere, or CAST
        * Currently support for Albedo, Normal, Specular, Smoothness, and Emissive
        * Either by using maps or factors (or both)
        * Skeletons: GLTF nodes, and automatically exported when the model is animated
    * Animations: GLTF or CAST, exported separately, including the skeleton so they can be merged in Blender
    * Audio: WAV, or the native format (Ogg Vorbis, Ogg Opus) when it can be extracted without re-encoding
        * Wwise IMA ADPCM and PTADPCM are decoded
        * Raw files: Exported as is
* Previews, shown side by side as Preview, Metadata and Raw tabs
    * Textures: Channel selection, mip and slice selection, with auto-detection of non-premultiplied alpha
    * Models: 3d preview with albedo applied
    * Audio: Waveform view with playback, for (AD)PCM, Vorbis and Opus
    * Metadata: Asset metadata as a tree
    * Raw files: Binary as hex, auto-analyzed to text, with support for huge files

## Download

Grab the latest zip from [Releases](https://github.com/jandk/valen/releases), extract it and run `Valen.exe`. It comes
with its own Java runtime, so there's nothing else to install.

## Building

Only needed if you want to build from source. Requires JDK 25. Clone with submodules, as `reversed-toolbox` lives under
`lib/`:

```shell
git clone --recurse-submodules https://github.com/jandk/valen.git
```

Build with the Maven wrapper (use `mvnw.cmd` on Windows):

```shell
./mvnw package
```

Add `-DskipITs` to skip the integration tests, as they read assets from an installed game (at a hardcoded path) and take
a while.

## Running

After building, run it with:

```shell
./mvnw -pl valen-app exec:exec
```

Games that use Oodle compression will load it from the game directory on Windows, or download it automatically
otherwise.

## Why

Why not? I've always been interested in how things tick. After a day of writing business logic, I enjoy stretching
different skills through this project. The original goal, which is still relevant today, is to document
the formats of every supported game. I believe this information should be publicly available for modding communities to
take advantage of, or general tinkering...

The goal is to document the file formats that are used in the games and provide a way to read them. Meanwhile, I've
written [010 Editor templates](https://github.com/jandk/010-templates) for all formats, so you can do with this
information whatever you want.

Full compatibility is pretty much guaranteed. If it can read a file, I mean all files of that type. With no exceptions.
If there are any, those are bugs.

## Game Support

For now a bit terse, but you have to start somewhere

| Game                               | Textures | Materials | Models | Skeletons | Animations | Hair | Audio |
|------------------------------------|:--------:|:---------:|:------:|:---------:|:----------:|:----:|:-----:|
| DOOM (2016)                        |    ✅    |    ✅     |   ✅   |    ✅     |     ✅     |  ➖  |  ✅   |
| DOOM Eternal                       |    ✅    |    ✅     |   ✅   |    ✅     |     ✅     |  ➖  |  ✅   |
| Indiana Jones and the Great Circle |    ✅    |    ✅     | 🟡 3/4 |    ✅     |     ❌     |  ✅  |  ✅   |
| DOOM: The Dark Ages                |    ✅    |    ✅     |   ✅   |    ✅     |     ✅     |  ✅  |  ✅   |

✅ Supported · 🟡 Partial · ❌ Not supported · ➖ Not applicable

### Planned:

* Wolfenstein 2: New Colossus
* Source 1 Games (Half-Life 2, Team Fortress 2, ...)
* ... (check the branches under `games`)

## (Not) Invented Here

Having a bad habit of not being satisfied with existing libraries, and for some functionality, there's even a complete
absence of any existing libraries, so there are a few custom implementations in here.

* [reversed-toolbox](https://github.com/reversed-wtf/reversed-toolbox): Buffers, binary IO, hashing and compression.
  Developed together with [@ShadelessFox](https://github.com/ShadelessFox), built here under `lib/`
* [tinyaudio](https://github.com/jandk/tinyaudio): Vorbis and Opus decoders in pure Java, so audio can be previewed and
  converted to WAV. Built here under `lib/`
* [tinybcdec](https://github.com/jandk/tinybcdec): BCn decoder, spun off into its own project
* [tinycast](https://github.com/jandk/tinycast): CAST exporter. There wasn't any available for Java yet, so I made one
* PNG exporter: the Java built-in still has the adaptive filtering bug for non-paletted images...
    * That, and it's written in Java itself, so there's no loss here, and I have more control
* GLTF exporter: Unlike dotnet, there's only a very confusing library available for GLTF the last time I checked,
  needs to be spun off into its own project as well
* There are some others planned...

## Todo

So. Much. Todo...

* World export. The code is there, but the export itself is still lacking
* Metallic and roughness factors in the GLTF material export
* Support more games, obviously
* EXR support for textures, because PNG is not enough for half/float textures
* Eventually a proper OpenGL renderer (for animations!)
* Nearest neighbor filtering for texture viewer

## Credits

* SamPT ([@brongo](https://github.com/brongo/)) - He did most of the leg work, and inspired me to dig in
* Shadeless ([@ShadelessFox](https://github.com/ShadelessFox)) and RED_EYE ([@REDxEYE](https://github.com/REDxEYE)) as
  my partners in crime haha
* [Doom 2016+ Modding Discord](https://discord.gg/fuvAdZrng) - For being a great community.
* XeNTaX Discord - Unfortunately closed, but it was awesome while it lasted.

## Disclaimer

Valen is an independent project. It is not sponsored by, endorsed by, or affiliated with id Software, MachineGames,
Bethesda Softworks, ZeniMax Media, Microsoft, or any other company whose games it supports.

All game assets, file formats, trademarks and other intellectual property belong to their respective owners.

## License

Copyright (C) 2023-2026 The Valen Authors

Valen is licensed under the [GNU General Public License v3.0](LICENSE).

Porting, translating or adapting Valen's code to another engine or tool, including plugins, add-ons, importers, game
mounts, asset tools or libraries, creates a derivative work. Such work must be released under the GPLv3 with its source
code and attribution to this project. This applies whether the code is copied by hand, rewritten from it, or generated
by an AI tool from it.
