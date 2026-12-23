mod assets;
mod controls;
mod strings_id;
mod world;

use assets::AssetBank;
use controls::{MobileControls, VIRTUAL_H, VIRTUAL_W};
use macroquad::prelude::*;
use strings_id::*;
use world::{DirectorPhase, GameWorld, CAM_H, CAM_W};

enum SceneKind {
    Quote,
    Game,
    Credits,
    PostCredits,
    EndScreen,
}

fn window_conf() -> Conf {
    Conf {
        window_title: "WBWWB Indonesia (Full Rust)".to_owned(),
        window_width: 960,
        window_height: 540,
        fullscreen: false,
        ..Default::default()
    }
}

#[macroquad::main(window_conf)]
async fn main() {
    macroquad::window::set_panic_handler(|msg, backtrace| async move {
        loop {
            clear_background(Color::from_rgba(120, 20, 20, 255));
            draw_text("RUST PANIC:", 24.0, 48.0, 28.0, WHITE);
            let mut y = 84.0;
            for line in msg.lines().take(8) {
                draw_text(line, 24.0, y, 18.0, YELLOW);
                y += 22.0;
            }
            y += 12.0;
            for line in backtrace.lines().take(14) {
                draw_text(line, 24.0, y, 14.0, LIGHTGRAY);
                y += 18.0;
            }
            next_frame().await;
        }
    });

    rand::srand(miniquad::date::now() as u64);

    let font = load_ttf_font_from_bytes(include_bytes!("../assets/fonts/ui_bold.ttf")).expect("embedded font failed");
    let mut assets = AssetBank::load_all_with_progress(font, |p| {
        clear_background(BLACK);
        let sw = screen_width();
        let sh = screen_height();
        let bw = 280.0;
        let bh = 22.0;
        let bx = (sw - bw) * 0.5;
        let by = sh * 0.5;
        draw_rectangle_lines(bx, by, bw, bh, 2.0, WHITE);
        draw_rectangle(bx + 2.0, by + 2.0, (bw - 4.0) * p, bh - 4.0, Color::from_rgba(224, 79, 62, 255));
        draw_text(&format!("{} {}%", LOADING_PREFIX, (p * 100.0) as i32), bx + 65.0, by - 12.0, 24.0, WHITE);
    })
    .await;

    let mut controls = MobileControls::default();
    let mut scene = SceneKind::Quote;
    let mut scene_timer = 0.0_f32;
    let mut world = GameWorld::new();
    let mut preloader_done = false;
    let mut bgm_park_started = false;

    // Offscreen render target for crisp 960x540 world & instant camera snapshot
    let world_rt = render_target(VIRTUAL_W as u32, VIRTUAL_H as u32);
    world_rt.texture.set_filter(FilterMode::Linear);

    // Preloader screen (Wait for player tap on MAIN button)
    while !preloader_done {
        let ev = controls.poll(false, assets.muted);
        if ev.toggle_mute { assets.muted = !assets.muted; }

        clear_background(BLACK);
        let (scale, ox, oy) = MobileControls::viewport_transform();
        set_camera(&Camera2D {
            target: vec2(VIRTUAL_W * 0.5, VIRTUAL_H * 0.5),
            zoom: vec2(2.0 / VIRTUAL_W, -2.0 / VIRTUAL_H),
            viewport: Some((ox as i32, oy as i32, (VIRTUAL_W * scale) as i32, (VIRTUAL_H * scale) as i32)),
            ..Default::default()
        });

        if let Some(bg1) = assets.textures.get("bg_preload") { draw_texture(bg1, 0.0, 0.0, WHITE); }
        if let Some(bg2) = assets.textures.get("bg_preload_2") { draw_texture(bg2, 0.0, 0.0, WHITE); }

        // Crisp MAIN button
        let bx = 278.0;
        let by = 250.0;
        draw_rectangle(bx - 110.0, by - 38.0, 220.0, 76.0, WHITE);
        assets.draw_text_centered(PLAY_BUTTON, bx, by, 34.0, BLACK);
        assets.draw_text_centered(PLAYING_TIME, bx, 336.0, 22.0, WHITE);
        for (i, line) in WARNING_LINES.iter().enumerate() {
            assets.draw_text_centered(line, bx, 392.0 + i as f32 * 24.0, 16.0, LIGHTGRAY);
        }

        set_default_camera();
        controls.draw(&assets, false);

        if let Some(vp) = ev.tap_at {
            if (vp.x - bx).abs() < 130.0 && (vp.y - by).abs() < 55.0 {
                assets.play_sfx("squeak", 1.0);
                preloader_done = true;
            }
        }
        if ev.shutter {
            assets.play_sfx("squeak", 1.0);
            preloader_done = true;
        }
        next_frame().await;
    }

    loop {
        let dt = get_frame_time().min(0.05);
        let in_world = matches!(scene, SceneKind::Game | SceneKind::PostCredits);
        let ev = controls.poll(in_world, assets.muted);

        if ev.toggle_mute {
            assets.muted = !assets.muted;
            if assets.muted { assets.stop_all_bgm(); }
        }
        if ev.restart_requested {
            assets.stop_all_bgm();
            world = GameWorld::new();
            scene = SceneKind::Quote;
            scene_timer = 0.0;
            bgm_park_started = false;
        }

        let (scale, ox, oy) = MobileControls::viewport_transform();
        let vp_tuple = (ox as i32, oy as i32, (VIRTUAL_W * scale) as i32, (VIRTUAL_H * scale) as i32);

        match scene {
            SceneKind::Quote => {
                if !controls.menu_open { scene_timer += dt; }
                clear_background(BLACK);
                set_camera(&Camera2D {
                    target: vec2(VIRTUAL_W * 0.5, VIRTUAL_H * 0.5),
                    zoom: vec2(2.0 / VIRTUAL_W, -2.0 / VIRTUAL_H),
                    viewport: Some(vp_tuple),
                    ..Default::default()
                });
                let a2 = ((scene_timer - 0.8) / 1.0).clamp(0.0, 1.0);
                let a3 = ((scene_timer - 3.5) / 1.0).clamp(0.0, 1.0);
                let a4 = ((scene_timer - 4.8) / 1.0).clamp(0.0, 1.0);
                assets.draw_text_centered(WBWWB, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 - 48.0, 38.0, Color::new(1.0, 1.0, 1.0, a2));
                assets.draw_text_centered(WSOTATOTSU, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 10.0, 22.0, Color::new(0.9, 0.9, 0.9, a2));
                assets.draw_text_centered(MARSHALL_MCLUHAN, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 70.0, 22.0, Color::new(0.8, 0.8, 0.8, a3));
                assets.draw_text_centered(MISATTRIBUTED, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 112.0, 18.0, Color::new(0.6, 0.6, 0.6, a4));

                if scene_timer >= 4.8 && !bgm_park_started {
                    bgm_park_started = true;
                    assets.play_bgm("bg_park", 0.8);
                }
                if scene_timer >= 7.2 || ev.tap_at.is_some() || ev.shutter {
                    if !bgm_park_started {
                        bgm_park_started = true;
                        assets.play_bgm("bg_park", 0.8);
                    }
                    scene = SceneKind::Game;
                    scene_timer = 0.0;
                }
            }
            SceneKind::Game => {
                if !controls.menu_open && !controls.editing_layout {
                    if let Some(pos) = ev.cam_move_to {
                        world.cam_x = pos.x;
                        world.cam_y = pos.y;
                    }
                    if ev.cam_move_by.length() > 0.01 {
                        world.cam_x += ev.cam_move_by.x;
                        world.cam_y += ev.cam_move_by.y;
                    }
                    world.clamp_camera();
                    world.update(dt, &assets);
                }

                // Render world to offscreen RT so camera snaps capture real pixels
                set_camera(&Camera2D {
                    target: vec2(world.view_x, world.view_y),
                    zoom: vec2(2.0 / VIRTUAL_W * world.view_scale, 2.0 / VIRTUAL_H * world.view_scale),
                    render_target: Some(world_rt.clone()),
                    ..Default::default()
                });
                clear_background(BLACK);
                world.draw_world(&assets);

                // Trigger shutter snapshot if requested
                if ev.shutter && !world.cam_frozen && world.phase == DirectorPhase::Idle {
                    let img = world_rt.texture.get_texture_data();
                    let sx = (world.cam_x - CAM_W * 0.5).clamp(0.0, VIRTUAL_W - CAM_W) as u32;
                    let sy = (world.cam_y - CAM_H * 0.5).clamp(0.0, VIRTUAL_H - CAM_H) as u32;
                    let sub = img.sub_image(Rect::new(sx as f32, sy as f32, CAM_W, CAM_H));
                    let tex = Texture2D::from_image(&sub);
                    tex.set_filter(FilterMode::Linear);
                    world.trigger_shutter(&assets, tex);
                }

                // Present to screen with shake / zoom-out laptop
                set_default_camera();
                clear_background(BLACK);
                set_camera(&Camera2D {
                    target: vec2(VIRTUAL_W * 0.5 - world.off_x, VIRTUAL_H * 0.5 - world.off_y),
                    zoom: vec2(2.0 / VIRTUAL_W * world.zoom_scale, -2.0 / VIRTUAL_H * world.zoom_scale),
                    viewport: Some(vp_tuple),
                    ..Default::default()
                });
                draw_texture_ex(
                    &world_rt.texture,
                    0.0,
                    0.0,
                    WHITE,
                    DrawTextureParams {
                        dest_size: Some(vec2(VIRTUAL_W, VIRTUAL_H)),
                        flip_y: true,
                        ..Default::default()
                    },
                );
                world.draw_camera_overlay(&assets);
                if world.snow_alpha > 0.01 {
                    if let Some(snow) = assets.textures.get("snow") {
                        draw_texture_ex(snow, 0.0, 0.0, Color::new(1.0, 1.0, 1.0, world.snow_alpha), DrawTextureParams { dest_size: Some(vec2(VIRTUAL_W, VIRTUAL_H)), ..Default::default() });
                    }
                }
                if world.zoom_started {
                    if let Some(laptop) = assets.textures.get("laptop") {
                        draw_texture(laptop, -816.0, -459.0, WHITE);
                    }
                }
                if world.finished_credits {
                    assets.stop_all_bgm();
                    scene = SceneKind::Credits;
                    scene_timer = 0.0;
                }
            }
            SceneKind::Credits => {
                if !controls.menu_open { scene_timer += dt; }
                clear_background(BLACK);
                set_camera(&Camera2D {
                    target: vec2(VIRTUAL_W * 0.5, VIRTUAL_H * 0.5),
                    zoom: vec2(2.0 / VIRTUAL_W, -2.0 / VIRTUAL_H),
                    viewport: Some(vp_tuple),
                    ..Default::default()
                });
                let idx = (scene_timer / 2.6) as usize;
                match idx {
                    0 => {
                        assets.draw_text_centered(CREATED_BY, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 - 30.0, 28.0, WHITE);
                        assets.draw_text_centered(NICKY_CASE, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 32.0, 54.0, WHITE);
                    }
                    1 => {
                        if let Some(c) = assets.textures.get("credits2") { draw_texture(c, 0.0, 0.0, WHITE); }
                        assets.draw_text_centered(MANY_THANKS, VIRTUAL_W * 0.5, 90.0, 28.0, WHITE);
                    }
                    2..=5 => {
                        let k = match idx { 2 => "credits3", 3 => "credits4", 4 => "credits5", _ => "credits6" };
                        if let Some(c) = assets.textures.get(k) { draw_texture(c, 0.0, 0.0, WHITE); }
                        assets.draw_text_centered(PATREON_SUPPORTERS, VIRTUAL_W * 0.5, 72.0, 26.0, WHITE);
                    }
                    6 => assets.draw_text_centered(LAST_BUT_NOT_LEAST, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 - 24.0, 28.0, WHITE),
                    _ => {
                        assets.draw_text_centered(THANK_YOU_FOR_PLAYING, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 10.0, 44.0, WHITE);
                        assets.draw_text_centered(FAN_TRANSLATE_NOTE, VIRTUAL_W * 0.5, VIRTUAL_H * 0.5 + 68.0, 18.0, LIGHTGRAY);
                    }
                }
                if scene_timer >= 23.0 || ev.tap_at.is_some() || ev.shutter {
                    assets.play_bgm("bg_nighttime", 0.8);
                    scene = SceneKind::PostCredits;
                    scene_timer = 0.0;
                }
            }
            SceneKind::PostCredits => {
                clear_background(BLACK);
                set_camera(&Camera2D {
                    target: vec2(VIRTUAL_W * 0.5, VIRTUAL_H * 0.5),
                    zoom: vec2(2.0 / VIRTUAL_W, -2.0 / VIRTUAL_H),
                    viewport: Some(vp_tuple),
                    ..Default::default()
                });
                if let Some(bg) = assets.textures.get("bg_dark") { draw_texture(bg, -100.0, -100.0, WHITE); }
                if let Some(sh) = assets.textures.get("bg_shade") { draw_texture(sh, 0.0, 0.0, WHITE); }
                if let Some(lv) = assets.atlases.get("lovers_watching") {
                    lv.draw_frame(0, VIRTUAL_W * 0.5 - 60.0, VIRTUAL_H * 0.5 + 85.0, 0.5, 1.0, 0.5, 0.5, 0.0, 1.0);
                    lv.draw_frame(1, VIRTUAL_W * 0.5 + 60.0, VIRTUAL_H * 0.5 + 85.0, 0.5, 1.0, 0.5, 0.5, 0.0, 1.0);
                }
                let candle_frame = ((get_time() * 8.0) as usize) % 5;
                if let Some(ca) = assets.atlases.get("candlelight") {
                    for (cx, cy) in [(468.6, 276.6), (535.7, 281.6), (612.0, 281.6), (679.7, 279.1), (421.8, 309.0), (363.1, 301.1), (726.1, 310.5)] {
                        ca.draw_frame(candle_frame, cx, cy, 0.5, 0.5, 0.5, 0.5, 0.0, 1.0);
                    }
                }
                if ev.tap_at.is_some() || ev.shutter {
                    assets.stop_bgm("bg_nighttime");
                    scene = SceneKind::EndScreen;
                }
            }
            SceneKind::EndScreen => {
                clear_background(BLACK);
                set_camera(&Camera2D {
                    target: vec2(VIRTUAL_W * 0.5, VIRTUAL_H * 0.5),
                    zoom: vec2(2.0 / VIRTUAL_W, -2.0 / VIRTUAL_H),
                    viewport: Some(vp_tuple),
                    ..Default::default()
                });
                assets.draw_text_centered(WBWWB, VIRTUAL_W * 0.5, 200.0, 36.0, WHITE);
                assets.draw_text_centered(FAN_TRANSLATE_NOTE, VIRTUAL_W * 0.5, 246.0, 18.0, LIGHTGRAY);
                draw_rectangle(VIRTUAL_W * 0.5 - 140.0, 300.0, 280.0, 56.0, Color::from_rgba(224, 79, 62, 255));
                assets.draw_text_centered(REPLAY_BUTTON, VIRTUAL_W * 0.5, 328.0, 20.0, WHITE);

                if let Some(vp) = ev.tap_at {
                    if (vp.x - VIRTUAL_W * 0.5).abs() < 150.0 && (vp.y - 328.0).abs() < 40.0 {
                        assets.play_sfx("squeak", 1.0);
                        world = GameWorld::new();
                        scene = SceneKind::Quote;
                        scene_timer = 0.0;
                        bgm_park_started = false;
                    }
                }
            }
        }

        set_default_camera();
        controls.draw(&assets, in_world);
        next_frame().await;
    }
}
