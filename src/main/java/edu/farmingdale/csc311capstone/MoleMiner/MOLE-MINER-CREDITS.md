# Mole Miner – Credits

Mole Miner plays like a classic tunnel-digging arcade game, but its name, characters, art and levels are its own. Every picture comes from another artist; nothing was drawn or generated for the game. The dirt layers, tunnels and pump line are plain colored shapes drawn in code.

## Art

| Files in MoleMinerGraphics | Source | Artist | Link | License / terms |
|---|---|---|---|---|
| miner_sheet.png, miner_world_tiles.png | 16Bit Miner Animated Character (Miner16Bit_AllFiles_v1.zip) | dkproductions | https://dkproductions.itch.io/16bit-miner-animated-character | Pay what you want. The page states no license terms, so we credit the artist. |
| mole_walk.png, mole_flat.png, ghost.png, poof.png, rock_break.png, tile_honey.png, radish.png, sky.png | Bunji Cottontale (bunji-cottontale.zip) | biodegradableguy (OpenGameArt) | https://opengameart.org/node/118819 | CC0 (public domain, no credit required; credited anyway) |

## Sounds

| Files in MoleMinerSounds | Source | Artist | Link | License / terms |
|---|---|---|---|---|
| walk_music.wav, game_over.wav, round_clear.wav, bonus.wav, miner_hit.wav | Playful 8-bit Sounds & Music | SpikyAndrew | https://spikyandrew.itch.io/playful-8-bit-sounds-and-music | Pay what you want; use for anything, credit appreciated but not required |
| pump.wav | Air pump (538779__garuda1982__air-pump.wav) | Garuda1982 (Freesound) | https://freesound.org/people/Garuda1982/sounds/538779/ | CC0 |
| pump_shot.mp3 | Webshooting sound effect (609198__coltptrhun__webshooting-sound-effect.mp3) | coltptrhun (Freesound) | https://freesound.org/people/coltptrhun/sounds/609198/ | CC BY 4.0 – credit required |
| pop.wav | Balloon Popping (764730__tean_brits29__balloon-popping.wav) | Tean_Brits29 (Freesound) | https://freesound.org/people/Tean_Brits29/sounds/764730/ | CC BY-NC 4.0 – credit required, non-commercial use only |
| rock_fall.wav, rock_land.wav | rock_falls_big_impact_pt_2_08012026 (865298__artninja__rock_falls_big_impact_pt_2_08012026.wav) | Artninja (Freesound) | https://freesound.org/people/Artninja/sounds/865298/ | CC BY 4.0 – credit required (the author asks to be credited) |
| squash.wav | Smush.wav (244493__zimbot__smush.wav) | zimbot (Freesound) | https://freesound.org/people/zimbot/sounds/244493/ | CC BY 4.0 – credit required |

- walk_music.wav = Playful_Stage - Loopable.wav, unchanged, renamed. Loops while the miner is moving and pauses when he stops (35% volume).
- pump.wav: one pump stroke cut from the 25 s recording (12.45 s to 13.05 s), made 6.7 dB louder, with a 15 ms fade in and a 0.1 s fade out. Plays on every pump.
- pump_shot.mp3: unchanged, renamed. Plays when the pump line shoots out.
- pop.wav: cut from 0.35 s to 0.85 s of the recording (the silence before the pop removed), made 6.1 dB louder (peak -3 dB), 5 ms fade in, 0.1 s fade out, saved as 16-bit WAV. Plays when a critter pops, in place of that last pump sound.
- rock_fall.wav: cut from 71.65 s to 72.25 s of the recording (a tumbling rumble), made 5 dB louder, 20 ms fade in, 0.15 s fade out, saved as 16-bit WAV. Plays when a rock starts to drop and stops when it lands.
- rock_land.wav: cut from 0.15 s to 0.90 s of the recording (one big impact), made 3 dB quieter, 5 ms fade in, 0.15 s fade out, saved as 16-bit WAV. Plays when a rock hits the ground.
- squash.wav: the first 0.6 s of the recording, made 3 dB quieter (peak -3 dB), 0.1 s fade out, saved as 16-bit WAV. Plays when a rock flattens a critter.
- game_over.wav = Playful_GameOver.wav, round_clear.wav = Playful_LevelUp.wav, bonus.wav = Playful_MajorPickup.wav (the radish), miner_hit.wav = Playful_Hit.wav (the miner is caught). All unchanged, renamed.

## How each asset was changed

- miner_sheet.png: Miner_AllAnimations_SpriteSheet.png, file unchanged, only renamed. The game cuts out the walk, climb, mining-right (used for digging sideways and for pumping), mining-down, idle and death rows, and draws every frame 40% lighter (each color moved 40% of the way to white) so the dark grey miner shows up in the black tunnels. Frames are flipped left/right in code when he faces left.
- miner_world_tiles.png: Miner16Bit_WorldTiles_01.png, file unchanged, only renamed. Only the small house is used, on the surface.
- mole_walk.png, mole_flat.png: sd_mole_walk_strip4.png and sd_mole_death.png, files unchanged, renamed. The mole is flipped in code to face left. When it is blown up, the code stretches it bigger with each pump (about 1.3x, 1.6x, 1.8x). When it travels through dirt it is drawn see-through.
- ghost.png: the pack's ghost.ase (Aseprite file) converted to PNG, pixels unchanged. Flipped, stretched when pumped and drawn see-through in dirt, like the mole.
- poof.png: fx_poof_strip5.png, unchanged, renamed. The pop when a critter bursts.
- rock_break.png: fx_break_strip6.png, unchanged, renamed. Drawn smaller (24x24) when a rock breaks.
- tile_honey.png: the pack's tile_honey.ase converted to PNG, pixels unchanged. Only the small diamond rock (16x16) is cut out and used, as the rock.
- radish.png: unchanged. The bonus item.
- sky.png: bg_sky.png, unchanged, renamed. A thin band of it is used as the sky above the dirt.
- menu_card.png: a screenshot Carlos took of Mole Miner itself (the mole and the miner in the tunnels, so it is made from the art above). Used as the game's card picture on the arcade menu, stretched to fill the card with sharp pixels.

## Code reused

- The pixel font is the one already written for Space Invaders (SpaceInvaders/graphics/PixelFont.java).
