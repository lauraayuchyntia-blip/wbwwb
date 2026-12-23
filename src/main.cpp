#include "assets.hpp"
#include "controls.hpp"
#include "raylib.h"
#include "strings_id.hpp"
#include "world.hpp"
#include <algorithm>
#include <cmath>
#include <cstdlib>
#include <ctime>

enum class SceneKind { Preloader, Quote, Game, Credits, PostCredits, EndScreen };

int main() {
    std::srand(static_cast<unsigned int>(std::time(nullptr)));

    SetConfigFlags(FLAG_WINDOW_RESIZABLE | FLAG_VSYNC_HINT);
    InitWindow(static_cast<int>(VIRTUAL_W), static_cast<int>(VIRTUAL_H), "WBWWB Indonesia (Pure C++)");
    SetTargetFPS(60);
    InitAudioDevice();

    AssetBank assets;
    assets.load_all();

    RenderTexture2D world_rt = LoadRenderTexture(static_cast<int>(VIRTUAL_W), static_cast<int>(VIRTUAL_H));
    SetTextureFilter(world_rt.texture, TEXTURE_FILTER_BILINEAR);

    MobileControls controls;
    GameWorld world;
    SceneKind scene = SceneKind::Preloader;
    float scene_timer = 0.0f;
    bool bgm_park_started = false;

    while (!WindowShouldClose()) {
        float dt = std::min(GetFrameTime(), 0.05f);
        assets.update_music();

        bool in_world = (scene == SceneKind::Game || scene == SceneKind::PostCredits);
        InputEvents ev = controls.poll(in_world);

        if (ev.toggle_mute) {
            assets.muted = !assets.muted;
            if (assets.muted) assets.stop_all_bgm();
        }
        if (ev.restart_requested) {
            assets.stop_all_bgm();
            world.reset();
            scene = SceneKind::Quote;
            scene_timer = 0.0f;
            bgm_park_started = false;
        }

        // Update simulation & render world to offscreen RT
        if (scene == SceneKind::Game) {
            if (!controls.menu_open && !controls.editing_layout) {
                if (ev.has_move_to) {
                    world.cam_x = ev.move_to.x;
                    world.cam_y = ev.move_to.y;
                }
                if (ev.move_by.x != 0.0f || ev.move_by.y != 0.0f) {
                    world.cam_x += ev.move_by.x;
                    world.cam_y += ev.move_by.y;
                }
                world.clamp_camera();
                world.update(dt, assets);
            }

            BeginTextureMode(world_rt);
            ClearBackground(BLACK);
            world.draw_world(assets);
            EndTextureMode();

            if (ev.shutter && !world.cam_frozen && world.phase == DirectorPhase::Idle) {
                Image img = LoadImageFromTexture(world_rt.texture);
                ImageFlipVertical(&img);
                float sx = std::clamp(world.cam_x - CAM_W * 0.5f, 0.0f, VIRTUAL_W - CAM_W);
                float sy = std::clamp(world.cam_y - CAM_H * 0.5f, 0.0f, VIRTUAL_H - CAM_H);
                ImageCrop(&img, Rectangle{sx, sy, CAM_W, CAM_H});
                Texture2D snap = LoadTextureFromImage(img);
                SetTextureFilter(snap, TEXTURE_FILTER_BILINEAR);
                UnloadImage(img);
                world.trigger_shutter(assets, snap);
            }
        }

        // Present to screen with letterboxed 960x540 virtual viewport
        float scale, ox, oy;
        MobileControls::viewport_transform(scale, ox, oy);
        Camera2D screen_cam{};
        screen_cam.offset = Vector2{ox, oy};
        screen_cam.target = Vector2{0.0f, 0.0f};
        screen_cam.rotation = 0.0f;
        screen_cam.zoom = scale;

        BeginDrawing();
        ClearBackground(BLACK);
        BeginMode2D(screen_cam);

        switch (scene) {
            case SceneKind::Preloader: {
                assets.draw_tex("bg_preload", 0, 0);
                assets.draw_tex("bg_preload_2", 0, 0);
                float bx = 278.0f, by = 250.0f;
                DrawRectangle(static_cast<int>(bx - 110), static_cast<int>(by - 38), 220, 76, WHITE);
                assets.draw_text_centered(StringsID::PLAY_BUTTON, bx, by, 34.0f, BLACK);
                assets.draw_text_centered(StringsID::PLAYING_TIME, bx, 336.0f, 22.0f, WHITE);
                for (int i = 0; i < 3; i++) {
                    assets.draw_text_centered(StringsID::WARNING_LINES[i], bx, 392.0f + i * 24.0f, 16.0f, LIGHTGRAY);
                }
                if ((ev.has_tap && std::fabs(ev.tap_at.x - bx) < 130.0f && std::fabs(ev.tap_at.y - by) < 55.0f) || ev.shutter) {
                    assets.play_sfx("squeak", 1.0f);
                    scene = SceneKind::Quote;
                    scene_timer = 0.0f;
                }
                break;
            }
            case SceneKind::Quote: {
                if (!controls.menu_open) scene_timer += dt;
                float a2 = std::clamp((scene_timer - 0.8f) / 1.0f, 0.0f, 1.0f);
                float a3 = std::clamp((scene_timer - 3.2f) / 1.0f, 0.0f, 1.0f);
                float a4 = std::clamp((scene_timer - 4.4f) / 1.0f, 0.0f, 1.0f);
                assets.draw_text_centered(StringsID::WBWWB, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f - 48.0f, 34.0f, Fade(WHITE, a2));
                assets.draw_text_centered(StringsID::WSOTATOTSU, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 10.0f, 20.0f, Fade(RAYWHITE, a2));
                assets.draw_text_centered(StringsID::MARSHALL_MCLUHAN, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 68.0f, 20.0f, Fade(LIGHTGRAY, a3));
                assets.draw_text_centered(StringsID::MISATTRIBUTED, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 108.0f, 16.0f, Fade(GRAY, a4));

                if (scene_timer >= 4.4f && !bgm_park_started) {
                    bgm_park_started = true;
                    assets.play_bgm("bg_park", 0.72f);
                }
                if (scene_timer >= 6.8f || ev.has_tap || ev.shutter) {
                    if (!bgm_park_started) {
                        bgm_park_started = true;
                        assets.play_bgm("bg_park", 0.72f);
                    }
                    scene = SceneKind::Game;
                    scene_timer = 0.0f;
                }
                break;
            }
            case SceneKind::Game: {
                Rectangle src{0, 0, VIRTUAL_W, -VIRTUAL_H};
                float dw = VIRTUAL_W * world.zoom_scale;
                float dh = VIRTUAL_H * world.zoom_scale;
                Rectangle dst{
                    (VIRTUAL_W - dw) * 0.5f + world.off_x,
                    (VIRTUAL_H - dh) * 0.5f + world.off_y,
                    dw, dh
                };
                DrawTexturePro(world_rt.texture, src, dst, Vector2{0, 0}, 0.0f, WHITE);
                world.draw_camera_overlay(assets);
                if (world.snow_alpha > 0.01f) {
                    assets.draw_tex("snow", 0, 0, Fade(WHITE, world.snow_alpha));
                }
                if (world.zoom_started) {
                    assets.draw_tex("laptop", -816, -459, WHITE);
                }
                if (world.finished_credits) {
                    assets.stop_all_bgm();
                    scene = SceneKind::Credits;
                    scene_timer = 0.0f;
                }
                break;
            }
            case SceneKind::Credits: {
                if (!controls.menu_open) scene_timer += dt;
                int idx = static_cast<int>(scene_timer / 2.6f);
                if (idx == 0) {
                    assets.draw_text_centered(StringsID::CREATED_BY, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f - 30.0f, 26.0f, WHITE);
                    assets.draw_text_centered(StringsID::NICKY_CASE, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 30.0f, 50.0f, WHITE);
                } else if (idx == 1) {
                    assets.draw_tex("credits2", 0, 0);
                    assets.draw_text_centered(StringsID::MANY_THANKS, VIRTUAL_W * 0.5f, 90.0f, 26.0f, WHITE);
                } else if (idx >= 2 && idx <= 5) {
                    const char* ck = (idx == 2) ? "credits3" : (idx == 3 ? "credits4" : (idx == 4 ? "credits5" : "credits6"));
                    assets.draw_tex(ck, 0, 0);
                    assets.draw_text_centered(StringsID::PATREON_SUPPORTERS, VIRTUAL_W * 0.5f, 72.0f, 24.0f, WHITE);
                } else if (idx == 6) {
                    assets.draw_text_centered(StringsID::LAST_BUT_NOT_LEAST, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f - 24.0f, 26.0f, WHITE);
                } else {
                    assets.draw_text_centered(StringsID::THANK_YOU_FOR_PLAYING, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 10.0f, 40.0f, WHITE);
                    assets.draw_text_centered(StringsID::FAN_TRANSLATE_NOTE, VIRTUAL_W * 0.5f, VIRTUAL_H * 0.5f + 66.0f, 16.0f, LIGHTGRAY);
                }
                if (scene_timer >= 22.0f || ev.has_tap || ev.shutter) {
                    assets.play_bgm("bg_nighttime", 0.72f);
                    scene = SceneKind::PostCredits;
                    scene_timer = 0.0f;
                }
                break;
            }
            case SceneKind::PostCredits: {
                assets.draw_tex("bg_dark", -100, -100);
                assets.draw_tex("bg_shade", 0, 0);
                auto lv = assets.atlases.find("lovers_watching");
                if (lv != assets.atlases.end()) {
                    lv->second.draw_frame(0, VIRTUAL_W * 0.5f - 60.0f, VIRTUAL_H * 0.5f + 85.0f, 0.5f, 1.0f, 0.5f, 0.5f, 0.0f, 1.0f);
                    lv->second.draw_frame(1, VIRTUAL_W * 0.5f + 60.0f, VIRTUAL_H * 0.5f + 85.0f, 0.5f, 1.0f, 0.5f, 0.5f, 0.0f, 1.0f);
                }
                int cf = static_cast<int>(GetTime() * 8.0) % 5;
                auto ca = assets.atlases.find("candlelight");
                if (ca != assets.atlases.end()) {
                    const float coords[7][2] = {{468.6f,276.6f},{535.7f,281.6f},{612.0f,281.6f},{679.7f,279.1f},{421.8f,309.0f},{363.1f,301.1f},{726.1f,310.5f}};
                    for (int i = 0; i < 7; i++) {
                        ca->second.draw_frame(cf, coords[i][0], coords[i][1], 0.5f, 0.5f, 0.5f, 0.5f, 0.0f, 1.0f);
                    }
                }
                if (ev.has_tap || ev.shutter) {
                    assets.stop_all_bgm();
                    scene = SceneKind::EndScreen;
                }
                break;
            }
            case SceneKind::EndScreen: {
                assets.draw_text_centered(StringsID::WBWWB, VIRTUAL_W * 0.5f, 200.0f, 34.0f, WHITE);
                assets.draw_text_centered(StringsID::FAN_TRANSLATE_NOTE, VIRTUAL_W * 0.5f, 246.0f, 16.0f, LIGHTGRAY);
                DrawRectangleRounded(Rectangle{VIRTUAL_W * 0.5f - 140.0f, 300.0f, 280.0f, 56.0f}, 0.25f, 6, Color{224, 79, 62, 255});
                assets.draw_text_centered(StringsID::REPLAY_BUTTON, VIRTUAL_W * 0.5f, 328.0f, 20.0f, WHITE);
                if (ev.has_tap && std::fabs(ev.tap_at.x - VIRTUAL_W * 0.5f) < 150.0f && std::fabs(ev.tap_at.y - 328.0f) < 40.0f) {
                    assets.play_sfx("squeak", 1.0f);
                    world.reset();
                    scene = SceneKind::Quote;
                    scene_timer = 0.0f;
                    bgm_park_started = false;
                }
                break;
            }
        }

        controls.draw(assets, in_world, assets.muted);
        EndMode2D();
        EndDrawing();
    }

    UnloadRenderTexture(world_rt);
    assets.unload_all();
    CloseAudioDevice();
    CloseWindow();
    return 0;
}
