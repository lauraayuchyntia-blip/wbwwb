#pragma once
#include "assets.hpp"
#include "controls.hpp"
#include "raylib.h"
#include "strings_id.hpp"
#include <algorithm>
#include <cmath>
#include <cstdlib>
#include <string>
#include <vector>

constexpr float CAM_W = 240.0f;
constexpr float CAM_H = 135.0f;

enum class PeepType { Circle, Square };
enum class PeepClass { Normal, Hat, Lover, Weirdo, Angry, Snobby, Nervous, Protest, Murder };
enum class Stage { Normal, Hat, Lovers, Snobby, Angry, Panic, Protest, Murder, End };
enum class DirectorPhase { Idle, Freeze, Flash, ShowTV, ZoomOut };

struct Peep {
    PeepType type = PeepType::Circle;
    PeepClass pclass = PeepClass::Normal;
    float x = 480.0f, y = 400.0f;
    float vx = 0.0f, vy = 0.0f;
    float tx = 480.0f, ty = 400.0f;
    float walk_timer = 0.0f;
    float bob = 0.0f;
    float dir = 1.0f;
    bool shocked = false;
    bool shouting = false;
    bool wearing_hat = false;
    bool dead = false;
    float state_timer = 0.0f;
    float action_cooldown = 0.0f;
};

struct BloodPool {
    float x = 0.0f, y = 0.0f;
    float radius = 12.0f;
    float alpha = 0.85f;
};

struct GameWorld {
    Stage stage = Stage::Normal;
    DirectorPhase phase = DirectorPhase::Idle;

    std::vector<Peep> peeps;
    std::vector<BloodPool> blood_pools;

    float cam_x = 480.0f, cam_y = 300.0f;
    bool cam_frozen = false;
    float cam_flash = 0.0f;
    float phase_timer = 0.0f;

    float view_x = VIRTUAL_W * 0.5f, view_y = VIRTUAL_H * 0.5f, view_scale = 1.0f;
    float off_x = 0.0f, off_y = 0.0f;
    float shake = 0.0f;
    float zoom_scale = 1.0f;
    float snow_alpha = 0.0f;
    bool zoom_started = false;
    bool finished_credits = false;

    Texture2D tv_photo{};
    bool has_tv_photo = false;
    const char* chyron_text = "";
    float chyron_timer = 0.0f;
    int news_level = 0;

    int snaps_hat = 0;
    int snaps_lover = 0;
    int snaps_angry = 0;
    int snaps_murder = 0;
    float cricket_timer = 0.0f;

    static float randf(float a, float b) {
        return a + (b - a) * (static_cast<float>(std::rand()) / static_cast<float>(RAND_MAX));
    }

    GameWorld() { reset(); }

    void reset() {
        if (has_tv_photo) {
            UnloadTexture(tv_photo);
            has_tv_photo = false;
        }
        peeps.clear();
        blood_pools.clear();
        stage = Stage::Normal;
        phase = DirectorPhase::Idle;
        cam_x = 480.0f;
        cam_y = 320.0f;
        cam_frozen = false;
        cam_flash = 0.0f;
        phase_timer = 0.0f;
        shake = 0.0f;
        zoom_scale = 1.0f;
        snow_alpha = 0.0f;
        zoom_started = false;
        finished_credits = false;
        chyron_text = "";
        chyron_timer = 0.0f;
        news_level = 0;
        snaps_hat = 0;
        snaps_lover = 0;
        snaps_angry = 0;
        snaps_murder = 0;
        cricket_timer = 0.0f;

        // Spawn iconic crowd of circles & squares
        for (int i = 0; i < 18; i++) {
            Peep p;
            p.type = (i % 2 == 0) ? PeepType::Circle : PeepType::Square;
            p.pclass = PeepClass::Normal;
            p.x = randf(90.0f, 870.0f);
            p.y = randf(260.0f, 500.0f);
            p.tx = p.x;
            p.ty = p.y;
            p.walk_timer = randf(0.5f, 3.0f);
            peeps.push_back(p);
        }
        // Star characters
        Peep hat_guy;
        hat_guy.type = PeepType::Circle;
        hat_guy.pclass = PeepClass::Hat;
        hat_guy.wearing_hat = true;
        hat_guy.x = 340.0f;
        hat_guy.y = 390.0f;
        hat_guy.tx = 520.0f;
        hat_guy.ty = 390.0f;
        peeps.push_back(hat_guy);

        Peep l1, l2;
        l1.type = PeepType::Circle; l1.pclass = PeepClass::Lover; l1.x = 660.0f; l1.y = 430.0f; l1.tx = 660.0f; l1.ty = 430.0f;
        l2.type = PeepType::Square; l2.pclass = PeepClass::Lover; l2.x = 702.0f; l2.y = 432.0f; l2.tx = 702.0f; l2.ty = 432.0f;
        peeps.push_back(l1);
        peeps.push_back(l2);

        Peep weirdo;
        weirdo.type = PeepType::Square;
        weirdo.pclass = PeepClass::Weirdo;
        weirdo.x = 240.0f;
        weirdo.y = 440.0f;
        peeps.push_back(weirdo);
    }

    void clamp_camera() {
        cam_x = std::clamp(cam_x, CAM_W * 0.5f, VIRTUAL_W - CAM_W * 0.5f);
        cam_y = std::clamp(cam_y, CAM_H * 0.5f, VIRTUAL_H - CAM_H * 0.5f);
    }

    bool in_cam(float x, float y, float pad = 24.0f) const {
        return std::fabs(x - cam_x) <= CAM_W * 0.5f + pad &&
               std::fabs(y - cam_y) <= CAM_H * 0.5f + pad;
    }

    void trigger_shutter(AssetBank& assets, Texture2D snap_tex) {
        if (has_tv_photo) UnloadTexture(tv_photo);
        tv_photo = snap_tex;
        has_tv_photo = true;

        assets.play_sfx("cam_snap", 1.0f);
        cam_flash = 1.0f;
        cam_frozen = true;
        phase = DirectorPhase::Freeze;
        phase_timer = 0.25f;
        shake = 6.0f;

        // Classify what the player captured!
        bool saw_hat = false, saw_lover = false, saw_angry = false, saw_murder = false;
        for (const auto& p : peeps) {
            if (!in_cam(p.x, p.y, 18.0f)) continue;
            if (p.pclass == PeepClass::Murder) saw_murder = true;
            if (p.pclass == PeepClass::Angry || p.shouting) saw_angry = true;
            if (p.pclass == PeepClass::Hat || p.wearing_hat) saw_hat = true;
            if (p.pclass == PeepClass::Lover) saw_lover = true;
        }

        if (saw_murder) {
            snaps_murder++;
            chyron_text = StringsID::CHYRON_KILLER;
            news_level = 3;
            assets.play_sfx("breaking_news", 1.0f);
            stage = Stage::End;
        } else if (saw_angry) {
            snaps_angry++;
            chyron_text = (snaps_angry % 2 == 1) ? StringsID::CHYRON_CRAZY_SQUARES : StringsID::CHYRON_CRAZY_CIRCLES;
            news_level = 2;
            assets.play_sfx("breaking_news", 0.9f);
            escalate_panic(assets);
        } else if (saw_hat) {
            snaps_hat++;
            chyron_text = (snaps_hat == 1) ? StringsID::CHYRON_NICE_HAT : StringsID::CHYRON_HMMMM;
            news_level = 1;
            assets.play_sfx("peep_huh", 0.85f);
            if (snaps_hat >= 2 && stage == Stage::Normal) {
                stage = Stage::Angry;
                spawn_angry_pair();
                assets.play_bgm("bg_panic", 0.7f);
            }
        } else if (saw_lover) {
            snaps_lover++;
            chyron_text = (snaps_lover == 1) ? StringsID::CHYRON_LOVER_CUTE : StringsID::CHYRON_LOVER_BORING;
            news_level = 1;
            assets.play_sfx("squeak", 0.8f);
        } else {
            chyron_text = StringsID::CHYRON_WHAT;
            news_level = 0;
            cricket_timer = 1.8f;
            assets.play_sfx("crickets", 0.7f);
        }
        chyron_timer = 3.2f;
    }

    void spawn_angry_pair() {
        for (int i = 0; i < 4; i++) {
            Peep a;
            a.type = (i % 2 == 0) ? PeepType::Square : PeepType::Circle;
            a.pclass = PeepClass::Angry;
            a.shouting = true;
            a.x = randf(150.0f, 810.0f);
            a.y = randf(300.0f, 490.0f);
            a.tx = a.x;
            a.ty = a.y;
            peeps.push_back(a);
        }
    }

    void escalate_panic(AssetBank& assets) {
        if (snaps_angry == 1) {
            for (auto& p : peeps) {
                if (p.pclass == PeepClass::Normal && randf(0, 1) < 0.45f) {
                    p.pclass = PeepClass::Angry;
                    p.shouting = true;
                }
            }
            assets.play_sfx("shout", 0.9f);
        } else if (snaps_angry == 2) {
            for (auto& p : peeps) {
                if (p.pclass == PeepClass::Normal) {
                    p.pclass = (randf(0, 1) < 0.5f) ? PeepClass::Angry : PeepClass::Nervous;
                    p.shocked = true;
                }
            }
            assets.play_sfx("scream", 0.85f);
            assets.play_bgm("bg_creepy", 0.72f);
            // Spawn the shooter/killer event
            Peep killer;
            killer.type = PeepType::Square;
            killer.pclass = PeepClass::Murder;
            killer.x = 260.0f;
            killer.y = 415.0f;
            killer.tx = 500.0f;
            killer.ty = 415.0f;
            peeps.push_back(killer);
            stage = Stage::Murder;
            chyron_text = StringsID::CHYRON_BE_SCARED;
        } else if (snaps_angry >= 3 && stage != Stage::End) {
            assets.play_sfx("gunshot", 1.0f);
            shake = 12.0f;
            for (auto& p : peeps) {
                if (!p.dead && p.pclass != PeepClass::Murder && randf(0, 1) < 0.35f) {
                    p.dead = true;
                    blood_pools.push_back(BloodPool{p.x, p.y, randf(14.0f, 26.0f), 0.9f});
                }
            }
        }
    }

    void update(float dt, AssetBank& assets) {
        if (cam_flash > 0.0f) cam_flash = std::max(0.0f, cam_flash - dt * 3.8f);
        if (chyron_timer > 0.0f) chyron_timer = std::max(0.0f, chyron_timer - dt);
        if (cricket_timer > 0.0f) cricket_timer = std::max(0.0f, cricket_timer - dt);

        if (shake > 0.0f) {
            off_x = randf(-shake, shake);
            off_y = randf(-shake, shake);
            shake = std::max(0.0f, shake - dt * 22.0f);
        } else {
            off_x = 0.0f;
            off_y = 0.0f;
        }

        // Director state machine
        if (phase != DirectorPhase::Idle) {
            phase_timer -= dt;
            if (phase == DirectorPhase::Freeze && phase_timer <= 0.0f) {
                phase = DirectorPhase::ShowTV;
                phase_timer = (stage == Stage::End) ? 2.6f : 1.4f;
            } else if (phase == DirectorPhase::ShowTV && phase_timer <= 0.0f) {
                cam_frozen = false;
                if (stage == Stage::End) {
                    phase = DirectorPhase::ZoomOut;
                    zoom_started = true;
                    phase_timer = 3.2f;
                    chyron_text = StringsID::CHYRON_END;
                    chyron_timer = 3.0f;
                } else {
                    phase = DirectorPhase::Idle;
                }
            } else if (phase == DirectorPhase::ZoomOut) {
                zoom_scale = std::max(0.56f, zoom_scale - dt * 0.14f);
                snow_alpha = std::min(0.35f, snow_alpha + dt * 0.15f);
                if (phase_timer <= 0.0f) {
                    finished_credits = true;
                }
            }
            return;
        }

        // Update peeps AI
        for (auto& p : peeps) {
            if (p.dead) continue;
            p.walk_timer -= dt;
            if (p.walk_timer <= 0.0f) {
                p.walk_timer = randf(1.2f, 3.8f);
                if (p.pclass == PeepClass::Lover) {
                    p.tx = p.x + randf(-18.0f, 18.0f);
                    p.ty = std::clamp(p.y + randf(-10.0f, 10.0f), 320.0f, 500.0f);
                } else if (p.pclass == PeepClass::Angry || p.pclass == PeepClass::Murder) {
                    p.tx = randf(120.0f, 840.0f);
                    p.ty = randf(280.0f, 505.0f);
                } else {
                    p.tx = randf(80.0f, 880.0f);
                    p.ty = randf(260.0f, 505.0f);
                }
            }
            float dx = p.tx - p.x;
            float dy = p.ty - p.y;
            float d = std::sqrt(dx * dx + dy * dy);
            float spd = (p.pclass == PeepClass::Angry || p.pclass == PeepClass::Murder) ? 92.0f : 48.0f;
            if (d > 4.0f) {
                p.vx = (dx / d) * spd;
                p.vy = (dy / d) * spd;
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                p.dir = (p.vx >= 0.0f) ? 1.0f : -1.0f;
                p.bob += dt * (spd * 0.22f);
            } else {
                p.vx = 0.0f;
                p.vy = 0.0f;
            }
            p.x = std::clamp(p.x, 42.0f, VIRTUAL_W - 42.0f);
            p.y = std::clamp(p.y, 240.0f, VIRTUAL_H - 22.0f);
        }
    }

    void draw_world(const AssetBank& assets) const {
        assets.draw_tex("bg", -100, -100, WHITE);

        // Blood pools under peeps
        for (const auto& b : blood_pools) {
            DrawEllipse(static_cast<int>(b.x), static_cast<int>(b.y + 4), b.radius, b.radius * 0.45f,
                        Color{170, 28, 28, static_cast<unsigned char>(b.alpha * 220)});
        }

        // Depth-sort peeps by Y
        std::vector<const Peep*> sorted;
        sorted.reserve(peeps.size());
        for (const auto& p : peeps) sorted.push_back(&p);
        std::sort(sorted.begin(), sorted.end(), [](const Peep* a, const Peep* b) { return a->y < b->y; });

        for (const auto* p : sorted) {
            draw_peep(assets, *p);
        }

        // Iconic central TV monitor
        assets.draw_tex("tv", 330, 170, WHITE);
        if (has_tv_photo) {
            Rectangle src{0, 0, static_cast<float>(tv_photo.width), -static_cast<float>(tv_photo.height)};
            Rectangle dst{374.0f, 198.0f, 212.0f, 120.0f};
            DrawTexturePro(tv_photo, src, dst, Vector2{0, 0}, 0.0f, WHITE);
        } else {
            DrawRectangle(374, 198, 212, 120, Color{24, 28, 34, 255});
            assets.draw_text_centered("LIVE", 480.0f, 258.0f, 22.0f, Color{224, 79, 62, 255});
        }

        // Breaking news chyron overlay when triggered
        if (chyron_timer > 0.0f && chyron_text && chyron_text[0] != '\0') {
            const char* key = (news_level >= 2) ? "chyron2" : (news_level == 1 ? "chyron" : "chyron3");
            assets.draw_tex(key, 330, 315, WHITE);
            assets.draw_text_centered(chyron_text, 480.0f, 360.0f, 16.0f, WHITE);
        }
    }

    void draw_peep(const AssetBank& assets, const Peep& p) const {
        if (p.dead) {
            auto it = assets.atlases.find("gore_bodies");
            if (it != assets.atlases.end()) {
                it->second.draw_frame(0, p.x, p.y, 0.5f, 0.8f, 0.45f, 0.45f, 0.0f, 1.0f);
            }
            return;
        }
        float bob_y = std::fabs(std::sin(p.bob)) * 4.0f;
        const char* body_key = (p.pclass == PeepClass::Angry || p.pclass == PeepClass::Murder) ? "body_red" : "body";
        auto bit = assets.atlases.find(body_key);
        if (bit != assets.atlases.end()) {
            bit->second.draw_frame(0, p.x, p.y - bob_y, 0.5f, 1.0f, 0.46f * p.dir, 0.46f, 0.0f, 1.0f);
        }

        // Face expression
        const char* face_key = "face";
        int fidx = (p.type == PeepType::Square) ? 1 : 0;
        if (p.pclass == PeepClass::Murder) { face_key = "face_murder"; fidx = 0; }
        else if (p.pclass == PeepClass::Angry || p.shouting) { face_key = "face_angry"; fidx = 0; }
        else if (p.pclass == PeepClass::Nervous || p.shocked) { face_key = "face_nervous"; fidx = 0; }
        else if (p.pclass == PeepClass::Snobby) { face_key = "face_snobby"; fidx = 0; }

        auto fit = assets.atlases.find(face_key);
        if (fit != assets.atlases.end()) {
            fit->second.draw_frame(fidx, p.x, p.y - 36.0f - bob_y, 0.5f, 0.5f, 0.42f * p.dir, 0.42f, 0.0f, 1.0f);
        }

        if (p.wearing_hat || p.pclass == PeepClass::Hat) {
            auto hit = assets.atlases.find("hatguy");
            if (hit != assets.atlases.end()) {
                hit->second.draw_frame(0, p.x, p.y - 54.0f - bob_y, 0.5f, 0.8f, 0.45f, 0.45f, 0.0f, 1.0f);
            }
        }
        if (p.pclass == PeepClass::Murder) {
            auto git = assets.atlases.find("weapon_gun");
            if (git != assets.atlases.end()) {
                git->second.draw_frame(0, p.x + 18.0f * p.dir, p.y - 26.0f - bob_y, 0.5f, 0.5f, 0.45f * p.dir, 0.45f, 0.0f, 1.0f);
            }
        }
    }

    void draw_camera_overlay(const AssetBank& assets) const {
        float lx = cam_x - CAM_W * 0.5f;
        float ly = cam_y - CAM_H * 0.5f;
        auto it = assets.textures.find("cam_frame");
        if (it != assets.textures.end()) {
            Rectangle src{0, 0, static_cast<float>(it->second.width), static_cast<float>(it->second.height)};
            Rectangle dst{lx, ly, CAM_W, CAM_H};
            DrawTexturePro(it->second, src, dst, Vector2{0, 0}, 0.0f, WHITE);
        } else {
            DrawRectangleLinesEx(Rectangle{lx, ly, CAM_W, CAM_H}, 3.0f, WHITE);
        }
        if (cam_flash > 0.01f) {
            unsigned char a = static_cast<unsigned char>(std::clamp(cam_flash, 0.0f, 1.0f) * 240.0f);
            DrawRectangle(static_cast<int>(lx), static_cast<int>(ly), static_cast<int>(CAM_W), static_cast<int>(CAM_H), Color{255, 255, 255, a});
        }
    }
};
