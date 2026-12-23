use macroquad::audio::{load_sound, play_sound, stop_sound, PlaySoundParams, Sound};
use macroquad::prelude::*;
use serde::Deserialize;
use std::collections::HashMap;

#[derive(Deserialize)]
struct AtlasRect {
    x: f32,
    y: f32,
    w: f32,
    h: f32,
}

#[derive(Deserialize)]
struct AtlasFrameEntry {
    frame: AtlasRect,
}

#[derive(Deserialize)]
struct AtlasMeta {
    image: String,
}

#[derive(Deserialize)]
struct AtlasJson {
    frames: HashMap<String, AtlasFrameEntry>,
    meta: AtlasMeta,
}

pub struct SpriteAtlas {
    pub texture: Texture2D,
    pub frames: Vec<Rect>,
    pub frame_w: f32,
    pub frame_h: f32,
}

impl SpriteAtlas {
    pub fn draw_frame(
        &self,
        frame_idx: usize,
        x: f32,
        y: f32,
        anchor_x: f32,
        anchor_y: f32,
        scale_x: f32,
        scale_y: f32,
        rotation: f32,
        alpha: f32,
    ) {
        if self.frames.is_empty() || alpha <= 0.005 {
            return;
        }
        let idx = frame_idx.min(self.frames.len() - 1);
        let src = self.frames[idx];
        let dest_w = src.w * scale_x.abs();
        let dest_h = src.h * scale_y.abs();
        let flip_x = scale_x < 0.0;
        let flip_y = scale_y < 0.0;

        let draw_x = x - dest_w * if flip_x { 1.0 - anchor_x } else { anchor_x };
        let draw_y = y - dest_h * if flip_y { 1.0 - anchor_y } else { anchor_y };

        draw_texture_ex(
            &self.texture,
            draw_x,
            draw_y,
            Color::new(1.0, 1.0, 1.0, alpha.clamp(0.0, 1.0)),
            DrawTextureParams {
                dest_size: Some(vec2(dest_w, dest_h)),
                source: Some(src),
                rotation,
                flip_x,
                flip_y,
                pivot: Some(vec2(x, y)),
            },
        );
    }
}

pub struct AssetBank {
    pub font: Font,
    pub textures: HashMap<&'static str, Texture2D>,
    pub atlases: HashMap<&'static str, SpriteAtlas>,
    pub sounds: HashMap<&'static str, Sound>,
    pub muted: bool,
}

const BITMAPS: &[(&str, &str)] = &[
    ("bg_preload", "sprites/bg_preload.png"),
    ("bg_preload_2", "sprites/bg_preload_2.png"),
    ("bg", "sprites/bg.png"),
    ("bg_dark", "sprites/bg_dark.png"),
    ("bg_shade", "sprites/bg_shade.png"),
    ("cam_frame", "sprites/cam/cam.png"),
    ("cam_flash", "sprites/cam/cam-flash.png"),
    ("tv", "sprites/tv.png"),
    ("chyron", "sprites/chyron.png"),
    ("chyron2", "sprites/chyron2.png"),
    ("chyron3", "sprites/chyron3.png"),
    ("snow", "sprites/snow.png"),
    ("laptop", "sprites/laptop.png"),
    ("credits1", "sprites/credits/credits0001.png"),
    ("credits2", "sprites/credits/credits0002.png"),
    ("credits3", "sprites/credits/credits0003.png"),
    ("credits4", "sprites/credits/credits0004.png"),
    ("credits5", "sprites/credits/credits0005.png"),
    ("credits6", "sprites/credits/credits0006.png"),
    ("credits7", "sprites/credits/credits0007.png"),
    ("credits8", "sprites/credits/credits0008.png"),
];

const ATLASES: &[(&str, &str)] = &[
    ("body", "sprites/peeps/body.json"),
    ("body_red", "sprites/peeps/body_red.json"),
    ("face", "sprites/peeps/face.json"),
    ("hat", "sprites/peeps/hat.json"),
    ("hatguy", "sprites/peeps/hatguy.json"),
    ("lovehat", "sprites/peeps/lovehat.json"),
    ("lover_shirt", "sprites/peeps/lover_shirt.json"),
    ("lover_panic", "sprites/peeps/lover_panic.json"),
    ("hangry", "sprites/peeps/hangry.json"),
    ("face_nervous", "sprites/peeps/face_nervous.json"),
    ("face_snobby", "sprites/peeps/face_snobby.json"),
    ("face_snobby_hmph", "sprites/peeps/face_snobby_hmph.json"),
    ("face_angry", "sprites/peeps/face_angry.json"),
    ("face_murder", "sprites/peeps/face_murder.json"),
    ("happy_weirdo", "sprites/peeps/happy_weirdo.json"),
    ("gun", "sprites/peeps/gun.json"),
    ("weapon_gun", "sprites/peeps/weapon_gun.json"),
    ("weapon_axe", "sprites/peeps/weapon_axe.json"),
    ("weapon_bat", "sprites/peeps/weapon_bat.json"),
    ("weapon_shotgun", "sprites/peeps/weapon_shotgun.json"),
    ("helping", "sprites/peeps/helping.json"),
    ("peace", "sprites/peeps/peace.json"),
    ("blood", "sprites/peeps/blood.json"),
    ("gore", "sprites/peeps/gore.json"),
    ("gore_bodies", "sprites/peeps/gore_bodies.json"),
    ("cricket", "sprites/misc/cricket.json"),
    ("candlelight", "sprites/misc/candlelight.json"),
    ("lovers_watching", "sprites/misc/lovers_watching.json"),
    ("preload_play", "sprites/misc/preload_play.json"),
];

const SOUNDS: &[(&str, &str)] = &[
    ("bg_park", "sounds/bg_park.ogg"),
    ("bg_panic", "sounds/bg_panic.ogg"),
    ("bg_creepy", "sounds/bg_creepy.ogg"),
    ("bg_nighttime", "sounds/bg_nighttime.ogg"),
    ("breaking_news", "sounds/breaking_news.ogg"),
    ("cam_snap", "sounds/cam_snap.ogg"),
    ("crickets", "sounds/crickets.ogg"),
    ("gun_cock", "sounds/gun_cock.ogg"),
    ("gunshot", "sounds/gunshot.ogg"),
    ("impact", "sounds/impact.ogg"),
    ("peep_gasp", "sounds/peep_gasp.ogg"),
    ("peep_hmph", "sounds/peep_hmph.ogg"),
    ("peep_hngh", "sounds/peep_hngh.ogg"),
    ("peep_huh", "sounds/peep_huh.ogg"),
    ("scream", "sounds/scream.ogg"),
    ("shotgun", "sounds/shotgun.ogg"),
    ("shout", "sounds/shout.ogg"),
    ("squeak", "sounds/squeak.ogg"),
];

impl AssetBank {
    pub fn total_count() -> usize {
        BITMAPS.len() + ATLASES.len() + SOUNDS.len()
    }

    pub async fn load_all_with_progress(
        font: Font,
        mut on_progress: impl FnMut(f32),
    ) -> Self {
        let mut textures = HashMap::new();
        let mut atlases = HashMap::new();
        let mut sounds = HashMap::new();
        let total = Self::total_count() as f32;
        let mut loaded = 0usize;

        for (key, path) in BITMAPS {
            if let Ok(tex) = load_texture(path).await {
                tex.set_filter(FilterMode::Linear);
                textures.insert(*key, tex);
            }
            loaded += 1;
            on_progress(loaded as f32 / total);
            next_frame().await;
        }

        for (key, json_path) in ATLASES {
            if let Ok(raw) = load_string(json_path).await {
                let clean = raw.trim_start_matches('\u{feff}');
                if let Ok(parsed) = serde_json::from_str::<AtlasJson>(clean) {
                    let dir = json_path.rsplit_once('/').map(|(d, _)| d).unwrap_or("");
                    let img_path = if dir.is_empty() {
                        parsed.meta.image.clone()
                    } else {
                        format!("{}/{}", dir, parsed.meta.image)
                    };
                    if let Ok(tex) = load_texture(&img_path).await {
                        tex.set_filter(FilterMode::Linear);
                        let mut keys: Vec<&String> = parsed.frames.keys().collect();
                        keys.sort();
                        let mut frames = Vec::with_capacity(keys.len());
                        let mut fw = 0.0;
                        let mut fh = 0.0;
                        for k in keys {
                            let r = &parsed.frames[k].frame;
                            if fw == 0.0 {
                                fw = r.w;
                                fh = r.h;
                            }
                            frames.push(Rect::new(r.x, r.y, r.w, r.h));
                        }
                        atlases.insert(
                            *key,
                            SpriteAtlas {
                                texture: tex,
                                frames,
                                frame_w: fw,
                                frame_h: fh,
                            },
                        );
                    }
                }
            }
            loaded += 1;
            on_progress(loaded as f32 / total);
            next_frame().await;
        }

        for (key, path) in SOUNDS {
            if let Ok(snd) = load_sound(path).await {
                sounds.insert(*key, snd);
            }
            loaded += 1;
            on_progress(loaded as f32 / total);
            next_frame().await;
        }

        Self {
            font,
            textures,
            atlases,
            sounds,
            muted: false,
        }
    }

    pub fn play_sfx(&self, key: &str, volume: f32) {
        if self.muted {
            return;
        }
        if let Some(snd) = self.sounds.get(key) {
            play_sound(
                snd,
                PlaySoundParams {
                    looped: false,
                    volume: volume.clamp(0.0, 1.0),
                },
            );
        }
    }

    pub fn play_bgm(&self, key: &str, volume: f32) {
        if let Some(snd) = self.sounds.get(key) {
            let v = if self.muted { 0.0 } else { volume.clamp(0.0, 1.0) };
            play_sound(
                snd,
                PlaySoundParams {
                    looped: true,
                    volume: v,
                },
            );
        }
    }

    pub fn stop_bgm(&self, key: &str) {
        if let Some(snd) = self.sounds.get(key) {
            stop_sound(snd);
        }
    }

    pub fn stop_all_bgm(&self) {
        for k in ["bg_park", "bg_panic", "bg_creepy", "bg_nighttime"] {
            self.stop_bgm(k);
        }
    }

    pub fn draw_text_centered(&self, text: &str, cx: f32, cy: f32, size: f32, color: Color) {
        let m = measure_text(text, Some(&self.font), size as u16, 1.0);
        draw_text_ex(
            text,
            cx - m.width * 0.5,
            cy + m.height * 0.32,
            TextParams {
                font: Some(&self.font),
                font_size: size as u16,
                color,
                ..Default::default()
            },
        );
    }
}
