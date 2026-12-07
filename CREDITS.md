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

The loading screen both TV games show when they open (`TvIntro/`, played by `TvBootIntro.java`), and the TV switching off when you quit (`TvPowerOff.java`). From [Pixabay](https://pixabay.com) under the Pixabay Content License (free to use, credit not required).

| File in `TvIntro/` | Used for | Pixabay source | Pixabay ID |
|---|---|---|---|
| `tv-on.mp3` (only the power-on click, 0.15–1.1 s, faded out) | The TV switching on | freesound_community, "tv television on off" | 6224 |
| `tv-off.mp3` (only the power-off click, 1.56–2.36 s, faded out) | The TV switching off when you quit | freesound_community, "tv television on off" | 6224 |
| `test-card.mp4` (6 s cut from 0:02, resized to 640×480, original sound replaced with a silent track), and `test-card.jpg` (its first frame) | The test card | ["Test Picture TV Broadcast Break"](https://pixabay.com/videos/test-picture-tv-broadcast-break-2141/) | 2141 |
| `glitch.mp3` (first 7 s, faded out) | The sound over the test card | soundreality, "glitch effect 3" | 530928 |


`TvIntro/snake-face.png` (the snake looking out of the dark TV after you quit Blackjack) was drawn for this project, based on the style and colors of hamuko27's snake head (see Snake above).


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

## Space Invaders

Every picture, sound and song comes from another artist; nothing was drawn or generated for the game. Exactly how each file was cut or changed is in `SpaceInvaders/SPACE-INVADERS-CREDITS.md`.

### Main menu, mode select and scoreboard
| Asset | Author | Source | License |
|---|---|---|---|
| Menu background (`SpaceInvadersGraphics/menu_bg_*.png`) | ansimuz (Luis Zuno) | ["Space Background" (old version) on itch.io](https://ansimuz.itch.io/space-background) | CC0 |
| Title music (`SpaceInvadersSounds/title_music.mp3`, song "11-8-2012 - 2") | Skye Ash | ["SKYETUNES" on itch.io](https://skyeash.itch.io/skyetunes) | CC0 (no blockchain, NFT or GenAI use) |

### Planet Defense
| Asset | Author | Source | License |
|---|---|---|---|
| Invaders (`Squid`, `Crab`, `Octopus` `_v1/_v2.png`), UFO, cannon, shots and explosion (`classic_sheet.png`), city and floor (`classic_city.png`, `classic_floor.png`) | Comp-3 Interactive | ["Invaders From Outerspace - Full Project Asset Pack" on itch.io](https://comp3interactive.itch.io/invaders-from-outerspace-full-project-asset-pack) | Free to use however you like; credit not required |
| Star background (`bg_blue_stars.png`) | ansimuz (Luis Zuno) | ["Space Background" on itch.io](https://ansimuz.itch.io/space-background) | CC0 |
| Music (`defense_music.mp3`, song "6-10-2015 - 1") | Skye Ash | ["SKYETUNES" on itch.io](https://skyeash.itch.io/skyetunes) | CC0 (no blockchain, NFT or GenAI use) |
| March beats, alien and cannon explosions, mystery ship sounds (`march_1-4.wav`, `alien_explode.wav`, `cannon_explode.wav`, `mystery_ship.wav`, `mystery_hit.wav`) and the aliens' shot (`enemy_shot.wav`) | RUOK | ["Action Game/SHMUP SFX Pack" on OpenGameArt](https://opengameart.org/node/172834) | CC0 (credit requested) |
| Cannon shot (`player_shot.wav`) | Juhani Junkala | ["512 Sound Effects (8-bit style)" on OpenGameArt](https://opengameart.org/content/512-sound-effects-8-bit-style) | CC0 |

### Extermination
| Asset | Author | Source | License |
|---|---|---|---|
| Player ship and engine flames (`player_ship.png`, `exhaust_1-4.png`) | Timberlate007 | ["Free Shoot'em Up starter Asset Pack" on itch.io](https://timberlate007.itch.io/shootem-up) | Free for personal/commercial use, editing OK, no reselling |
| Player shots and rocket, bomb and heart icons, enemy deaths, flak explosion (`player_bullet_*.png`, `bomb_stock_art.png`, `heart_stock_art.png`, `enemy_death_frame1-4.png`, `flak_gun_explosion_frame1-8.png`) | capttainjack | ["Shmup Shots, Explosions and Pickups 16x16" on itch.io](https://capttainjack.itch.io/shmup-shots-explosions-and-pickups-16x16) | Commercial use and editing OK; not to be shared on their own |
| Power and point pick-ups (`small_power_box.png`, `big_power_box.png`, `score_box.png`) | SimJo Fiction | ["10 FREE pick-ups" on itch.io](https://simjo-fiction.itch.io/10-free-pick-ups) | Free for personal/commercial use, no redistributing |
| Enemy bullets (`enemy_bullets.png`, rearranged from the sheet) | FoX71 | ["Fox's Shot sheet (ShotSheetX)" on itch.io](https://fox717.itch.io/shotsheetx) | Free to use and edit; **credit required as "FoX71"** |
| Laser beam bomb (`laser_beam.png`) | linkninja | ["Charged Laser Beam" on itch.io](https://linkninja.itch.io/charging-laser-animation) | Free for any project, no credit needed |
| Barrier bomb (`barrier_shield.png`, `barrier_burst.png`) | Pipoya | ["VFX HEX Shield" on itch.io](https://pipoya.itch.io/pipoya-free-vfx-hex-shield) | Free for personal/commercial use, editing OK |
| Stage background (`bg_blue_back`, `bg_blue_stars`, `bg_planet_big`, `bg_planet_small`, `bg_asteroid_1`, `bg_asteroid_2`) | ansimuz (Luis Zuno) | ["Space Background" on itch.io](https://ansimuz.itch.io/space-background) | CC0 |
| Stars and black hole (`bg_big_star`, `bg_big_star_2`, `bg_black_hole`, `bg_rotary_star`) | Baldur, published by Foozle | ["Void - Environment Pack" on itch.io](https://foozlecc.itch.io/void-environment-pack) | CC0 |
| Boss background (`bg_ring_back`, `bg_ring_planet`) | ansimuz (Luis Zuno) | "Space Backgrounds 3" (Ring), paid pack on itch.io | Personal/commercial use, editing OK, no redistributing |
| Boss asteroid (`bg_rock_asteroid.png`) | Dolkyns | ["Asteroid Pack - Animated 2D Game Assets" on itch.io](https://dolkyns.itch.io/asteroid-pack-animated-2d-game-assets) | TODO: check the license on the page |
| Journey map planet (`map_uranus.png`; `map_earth.png` and `map_sun.png` are in the folder but no longer shown) | Batuhan (andelrodis) | ["Pixel Planet Pack" on itch.io](https://andelrodis.itch.io/solar-system-pack) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), credit required |
| Stage music (`level_music.mp3`, "2-27-2016 - 2") and boss music (`boss_music.mp3`, "4-1-2016 - 1") | Skye Ash | ["SKYETUNES" on itch.io](https://skyeash.itch.io/skyetunes) | CC0 (no blockchain, NFT or GenAI use) |
| Asteroid rumble (`asteroid_rumble.mp3`, from "Earthquake") | NoahBangs | [Freesound](https://freesound.org/people/NoahBangs/sounds/636092/) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), credit required |
| Ship shot (`player_shot.wav`) | Juhani Junkala | ["512 Sound Effects (8-bit style)" on OpenGameArt](https://opengameart.org/content/512-sound-effects-8-bit-style) | CC0 |
| Full-power rocket (`player_rocket.wav`, "Futuristic Grenade Launcher") | PedroGuyman | [Freesound](https://freesound.org/people/PedroGuyman/sounds/470709/) | CC0 |
| Enemy shot (`enemy_shot.wav`) | RUOK | ["Action Game/SHMUP SFX Pack" on OpenGameArt](https://opengameart.org/node/172834) | CC0 (credit requested) |
| Laser beam sound (`laser_beam.wav`) | frosty ham | ["Laser Beam" on OpenGameArt](https://opengameart.org/content/laser-beam) | CC0 |
| Barrier sound (`barrier.wav`, "Ethereal Teleport") | Breviceps | [Freesound](https://freesound.org/people/Breviceps/sounds/466829/) | CC0 |

`SpaceInvadersGraphics/player_bullet.png` is an older bullet picture that the game no longer uses.


## Mole Miner

Mole Miner plays like a classic tunnel-digging arcade game, but its name, characters, art and levels are its own. Every picture and sound comes from another artist; the dirt, tunnels and pump line are plain shapes drawn in code. Exactly how each file was cut or changed is in `MoleMiner/MOLE-MINER-CREDITS.md`.

### Graphics
| Asset | Author | Source | License |
|---|---|---|---|
| Miner and the house on the surface (`MoleMinerGraphics/miner_sheet.png`, `miner_world_tiles.png`), drawn 40% lighter in code | dkproductions | ["16Bit Miner Animated Character" on itch.io](https://dkproductions.itch.io/16bit-miner-animated-character) | Pay what you want; no license terms stated, so the artist is credited |
| Mole, ghost, pop and rock-break effects, rock, radish and sky (`mole_walk.png`, `mole_flat.png`, `ghost.png`, `poof.png`, `rock_break.png`, `tile_honey.png`, `radish.png`, `sky.png`) | biodegradableguy | ["Bunji Cottontale" on OpenGameArt](https://opengameart.org/node/118819) | CC0 |
| Arcade menu card (`menu_card.png`) | A screenshot of Mole Miner itself, made from the art above | — | — |

### Sound effects and music
| File in `MoleMinerSounds/` | Used for | Author | Source | License |
|---|---|---|---|---|
| `walk_music.wav`, `game_over.wav`, `round_clear.wav`, `bonus.wav`, `miner_hit.wav` | Walking music, game over, round clear, the radish, the miner getting caught | SpikyAndrew | ["Playful 8-bit Sounds & Music" on itch.io](https://spikyandrew.itch.io/playful-8-bit-sounds-and-music) | Pay what you want; use for anything |
| `pump.wav` (one stroke cut out) | Each pump | Garuda1982 | [Freesound](https://freesound.org/people/Garuda1982/sounds/538779/) | CC0 |
| `pump_shot.mp3` | The pump line shooting out | coltptrhun | [Freesound](https://freesound.org/people/coltptrhun/sounds/609198/) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), credit required |
| `pop.wav` (trimmed) | A critter popping | Tean_Brits29 | [Freesound](https://freesound.org/people/Tean_Brits29/sounds/764730/) | [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/), credit required, non-commercial only |
| `rock_fall.wav`, `rock_land.wav` (two parts cut out) | A rock falling and landing | Artninja | [Freesound](https://freesound.org/people/Artninja/sounds/865298/) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), credit required |
| `squash.wav` (trimmed) | A rock flattening a critter | zimbot | [Freesound](https://freesound.org/people/zimbot/sounds/244493/) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), credit required |

The pixel font is the one written for Space Invaders (`SpaceInvaders/graphics/PixelFont.java`).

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
