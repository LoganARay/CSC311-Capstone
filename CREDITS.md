# Credits

Outside art and sound used in this project.

## Snake

### Graphics
| Asset | Author | Source | License |
|---|---|---|---|
| Snake head, body, turns, tail, apple (`SnakeGraphics/snake/`) | hamuko27 | ["Snake Game Assets (free)" on itch.io](https://hamuko27.itch.io/snake-game-assets-free) | Listed as free on itch.io; no specific license stated |
| Golden apple, gray "X eyes" heads (`SnakeGraphics/snake/`) | Recolored from hamuko27's apple and heads | same as above | same as above |
| Rock (`SnakeGraphics/snake/rock.png`) | Made for this project | — | — |
| Heart (`SnakeGraphics/snake/heart.png`), shrunk from 64x64 to 32x32 | Iamrenz | ["Real heart" on itch.io](https://iamrenz.itch.io/real-heart) | Listed as free ("Enjoy my game assets for free"); no specific license stated |
| Skull candle and oil lantern (`SnakeGraphics/market/skull-candle.png`, `lantern.png`) | certainity | ["Haunted Evidence Lite" on itch.io](https://certainity.itch.io/haunted-evidence-lite-free-horror-props) | Free for personal and commercial projects, editing allowed, credit appreciated; no reselling/redistributing the files, no AI training |
| Clock, hammer, whip, altar, door, arrow (`SnakeGraphics/market/`) | Made for this project | — | — |
| Grass (`SnakeGraphics/grass/`): 3 tiles from GRASS+.png (one rotated) | SciGho | ["GRASS+" on itch.io](https://ninjikin.itch.io/grass) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) (as listed on the page; the author asks for credit) |
| TV (`SnakeGraphics/tv.png`): "Loewe Planus CRT TV, 1995, front" (2017). Changes: straightened, cropped, resized, screen cut out | Morn | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Loewe_Planus_CRT_TV,_1995,_front.jpg) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Our edited tv.png is shared under the same license. |
| Menu buttons (`SnakeGraphics/Buttons/`): blank jelly button; recolored red for Quit; glowing "selected" versions added | mmkhlv | ["Game Interface kit" on itch.io](https://mmkhlv.itch.io/game-interface-ui-kit) | Free for personal and commercial projects; editing allowed; no reselling; credit appreciated |

### Font
| Font | Author | Source | License |
|---|---|---|---|
| Press Start 2P (`SnakeFonts/PressStart2P-Regular.ttf`) | CodeMan38 | [Google Fonts](https://fonts.google.com/specimen/Press+Start+2P) | [SIL Open Font License 1.1](https://openfontlicense.org) — license file included as `SnakeFonts/OFL.txt` |

### Sound effects
`apple.wav` (eating an apple; converted to 16-bit and padded with a little silence so it never gets dropped): TODO: where it came from (the name "pickupCoin.wav" is what the free sound maker jsfxr / sfxr.me names its coin sounds).

The rest are from [Pixabay](https://pixabay.com) under the Pixabay Content License (free to use, credit not required).

| File in `SnakeSounds/` | Used for | Pixabay uploader | Pixabay ID |
|---|---|---|---|
| `golden-apple.mp3` (trimmed) | Eating a golden apple | lesiakower | 145251 |
| `crash.mp3` (trimmed) | Hitting a wall, rock or yourself | DRAGON-STUDIO | 376874 |
| `funeral-march.mp3` | Losing | Composiia | 260615 |
| `game-over-voice.mp3` (trimmed) | Losing | koiroylers | 355993 |
| `win.mp3` | Filling the board | u_it78ck90s3 | 331233 |
| `static.mp3` (trimmed to 2.2 s) | TV static after a crash | lenspulse | 597768 |
| `hammer-break.mp3` (trimmed) | The hammer breaking | lordsonny | 194553 |
| `whip-snap.mp3` (trimmed) | The whip snapping | soundreality | 390706 |
| `rewind.mp3` (trimmed to 1.8 s) | The clock turning time back | vjgalaxy | 618368 |
| `market-music.mp3` (re-encoded smaller) | Black market music, loops | kiravale | 593677 |
| `not-enough.mp3` | Not enough apples to buy | turning_pages | 608634 |
| `creepy-laugh.mp3` (made 9 dB louder) | Buying something in the black market | freesound_community | 36864 |
| `door-creak.mp3` | Reaching the black market door | DRAGON-STUDIO | 472357 |


## TV intro (Snake and Blackjack)

The loading screen both TV games show when they open (`TvIntro/`, played by `TvBootIntro.java`). From [Pixabay](https://pixabay.com) under the Pixabay Content License (free to use, credit not required).

| File in `TvIntro/` | Used for | Pixabay source | Pixabay ID |
|---|---|---|---|
| `tv-on.mp3` (only the power-on click, first 1.1 s, faded out) | The TV switching on | freesound_community, "tv television on off" | 6224 |
| `test-card.mp4` (6 s cut from 0:02, resized to 640×480, sound removed) | The test card | ["Test Picture TV Broadcast Break"](https://pixabay.com/videos/test-picture-tv-broadcast-break-2141/) | 2141 |
| `glitch.mp3` (first 7 s, faded out) | The sound over the test card | soundreality, "glitch effect 3" | 530928 |


## Blackjack

Played inside the same TV as Snake, so it also uses the TV picture (`SnakeGraphics/tv.png`), the static sound (`SnakeSounds/static.mp3`) and the Press Start 2P font credited above.

| Asset | Author | Source | License |
|---|---|---|---|
| Card faces and backs (`BlackJackGraphics/cards/`) | jfredd | ["Pixel Cards" on itch.io](https://jfredd.itch.io/pixel-cards) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) (public domain) |
| Card sounds (`BlackJackSounds/card-1.wav` … `card-7.wav`): split into seven single snaps, converted to WAV, padded with a little silence and evened out in volume | freesound_community | [Pixabay](https://pixabay.com/users/freesound_community-46691455/), "sd card sounds", ID 38745 | Pixabay Content License (free to use, credit not required) |
| Candle, 6-frame flame (`BlackJackGraphics/props/candle.png`) | tapatilorenzo | ["Animated candle" on OpenGameArt](https://opengameart.org/content/animated-candle) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| Bottles (`props/bottle-1.png`, `bottle-2.png`): two bottles cut from the sheet and shrunk to pixel art | Hansjörg Malthaner ([Varkalandar](http://opengameart.org/users/varkalandar)) | ["Isometric Potion Bottles" on OpenGameArt](https://opengameart.org/content/isometric-potion-bottles) | [CC-BY 4.0](https://creativecommons.org/licenses/by/4.0/) (also offered as CC-BY 3.0 / CC-BY-SA): credit "Hansjörg Malthaner" with a link to his OpenGameArt page, as he asks |
| Dealer's mask (`props/mask.png`): first frame of the GIF | Charlie (animation), from StumpyStrust's ["Creepy Thing"](https://opengameart.org/content/creepy-thing) | ["Animated Creepy Thing" on OpenGameArt](https://opengameart.org/content/animated-creepy-thing) | The original "Creepy Thing" is [CC0](https://creativecommons.org/publicdomain/zero/1.0/); the animation lists no license, and asks for credit "What ever you like" |
| Skull (`props/skull.png`: `skull006.png`), drawn twice its size | raynoa | ["Free 32x32 Head to Skull pixel icons" on itch.io](https://raynoa.itch.io/32x32-head-icons) | Free download (pay what you want); no separate license listed |
| Hand lying on the table (`props/hand.png`, flipped and shrunk to pixel art; `props/hand-black.png` is the same hand in black, used for the dealer's slam) and your thumb (`props/thumb.png`, cropped from the same photo) | Ragnar Random | ["Fantasy FPS Hands" on OpenGameArt](https://opengameart.org/content/fantasy-fps-hands) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) (no credit required; the author asks for a link back to OpenGameArt if you do credit) |
| Chest (`props/chest.png`): "wooden-chest_48px_scroller_outline_lit" sheet | Frakassets | ["Free Wooden Chest" on itch.io](https://frakassets.itch.io/free-wooden-chest) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/): credit "Frakassets" |
| Buttons and count plaques (`BlackJackGraphics/ui/buttons.png`): three buttons cut from the tilesheet (normal, hover, selected) | Hypnobius | ["Dark Ages UI" on itch.io](https://hypnobius.itch.io/dark-ages-ui) | Free for personal and commercial projects, editing allowed, credit appreciated; no reselling or redistributing the pack, no NFTs or AI training. Only the three buttons we use are included, not the pack. |
| Graveyard shown when you lose all your chips (`BlackJackGraphics/graveyard.png`, the 8 GIF frames side by side) | Unknown: couldn't trace the original artist | Found on Pinterest ([board](https://se.pinterest.com/bokunounashi/)) | Unknown. A Pinterest pin is a repost, not a license; if you can find the original artist, credit them here and check their terms |
| Slam when you lose (`BlackJackSounds/slam.wav`): the first hit only, cut out, faded and padded | freesound_community | "Hit on table", Pixabay ID 43639 ([profile](https://pixabay.com/users/freesound_community-46691455/)) | Pixabay Content License (free to use, credit not required) |
| Graveyard music (`BlackJackSounds/music-game-over.mp3`), loops | Universfield | "Dark Music Box Tension 30s", Pixabay ID 476685 ([profile](https://pixabay.com/users/universfield-28281460/)) | Pixabay Content License (free to use, credit not required) |
| Table music, played in order and looped. All re-encoded to 96 kbps mono to keep the project small. Music 1 (`music-1.mp3`) | Universfield | "Horror Background Atmosphere 025", Pixabay ID 499631 | Pixabay Content License (free to use, credit not required) |
| Table music 2 (`music-2.mp3`) | Universfield | "Horror Background Atmosphere 06", Pixabay ID 199279 | Pixabay Content License (free to use, credit not required) |
| Table music 3 (`music-3.mp3`) | freesound_community | "Halloween Creepy Music Bed", Pixabay ID 25814 | Pixabay Content License (free to use, credit not required) |
| Table music 4 (`music-4.mp3`) | freesound_community | "Creepy Antique German Music Box", Pixabay ID 56976 | Pixabay Content License (free to use, credit not required) |
| Table music 5 (`music-5.mp3`) | Universfield | "Eerie Suspense Atmosphere", Pixabay ID 345816 | Pixabay Content License (free to use, credit not required) |
| The dealer's voice, a blip for each letter he says (`BlackJackSounds/voice.wav`, made a little louder) | gastervoice | "Voice Gaster 6", Pixabay ID 384666 ([profile](https://pixabay.com/users/gastervoice-51627349/)) | Pixabay Content License (free to use, credit not required) |
| Menu beep (`BlackJackSounds/beep.wav`): hovering, moving the selection and selecting | liecio | "Menu Beep Short Tone B", Pixabay ID 533775 ([profile](https://pixabay.com/users/liecio-3298866/)) | Pixabay Content License (free to use, credit not required) |
| Cloth rustle when you lower and raise your hand (`BlackJackSounds/cloth-down.wav`, `cloth-up.wav`): two grabs cut from the recording | soundque | "Cloth Grab Foley", Pixabay ID 445581 ([profile](https://pixabay.com/users/soundque-53414282/)) | Pixabay Content License (free to use, credit not required) |
| Roar when the dealer says "NOW." (`BlackJackSounds/roar.wav`: the first 3 seconds, faded out) | freesound_community | "Low Monster Roar", Pixabay ID 97413 | Pixabay Content License (free to use, credit not required) |
| Candle blown out when you win Survival (`BlackJackSounds/candle-out.wav`): one blow cut from the recording | freesound_community | "Man Blowing Candle Out", Pixabay ID 102026 | Pixabay Content License (free to use, credit not required) |
| Door unlocking and opening (`BlackJackSounds/door-open.wav`) | Dragon Studio | "Heavy Door Unlocking", Pixabay ID 515258 ([profile](https://pixabay.com/users/dragon-studio-38165424/)) | Pixabay Content License (free to use, credit not required) |
| Door that opens when you win Survival (`props/door.png`: the first door's 4 opening frames, shrunk to pixel art; `props/door-light.png`: the light inside it, made from the open frame) | TheRealFusion (posted by JitsuKoan) | ["Demon Door" on itch.io](https://jitsukoan.itch.io/demon-door) | Free to use, free to edit, commercial use allowed; credited to TheRealFusion |
| Night sky after you walk through the door (`BlackJackGraphics/night-sky.png`: the GIF's 107 frames at half size, played 2.5x slower) | Unknown: couldn't trace the original artist | Found on Pinterest ([pin](https://www.pinterest.com/pin/173107179424812847/)) | Unknown. A Pinterest pin is a repost, not a license; if you can find the original artist, credit them here and check their terms |
| Table, the dealer's mat, your palm behind the cards (drawn in code) | Made for this project | — | — |

The look (dark cabin, candlelight, hooded dealer) is inspired by the game *Inscryption*; nothing from that game is used.


## Pong

The neon court, paddles, ball, particles and interface are original JavaFX drawings made for this project. All eight cues in `PongSounds/` are original, mathematically synthesized sine-wave melodies and effects made for this project. No third-party game artwork or audio is used.

## Pac-Man

The maze treatment, vector characters, fruit, animations and interface are original JavaFX drawings made for this project. The ten WAV cues in `PacmanSounds/` are original mathematically synthesized sine-wave melodies and effects. No proprietary Pac-Man artwork, recordings or fonts are included.

## Arcade application dashboard

The shared dashboard, login and registration illustrations are original, locally
rendered JavaFX Canvas artwork in `dashboard/ArcadeArt.java`. All eight game
thumbnails and the arcade cabinet were drawn for this project from geometric
shapes and original pixel masks. No mockup screenshots were cropped or embedded.
The navigation line icons in `dashboard/Icons.java` are original SVG path drawings.

The cabinet marquee reuses the project's existing **Press Start 2P** font,
licensed under the SIL Open Font License (see `SnakeFonts/OFL.txt`). All other
dashboard text uses the platform's system font. Existing individual game assets
and their credits are unchanged.
