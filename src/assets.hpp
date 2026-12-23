#pragma once
#include "raylib.h"
#include <algorithm>
#include <cmath>
#include <cstring>
#include <string>
#include <unordered_map>
#include <vector>

struct SpriteAtlas {
    Texture2D texture{};
    std::vector<Rectangle> frames;
    bool loaded = false;

    void draw_frame(int frame_idx, float x, float y,
                    float anchor_x, float anchor_y,
                    float scale_x, float scale_y,
                    float rotation_rad, float alpha) const {
        if (!loaded || frames.empty() || alpha <= 0.01f) return;
        int idx = std::clamp(frame_idx, 0, static_cast<int>(frames.size()) - 1);
        Rectangle src = frames[idx];
        float dw = src.width * std::fabs(scale_x);
        float dh = src.height * std::fabs(scale_y);
        if (scale_x < 0.0f) src.width = -src.width;
        if (scale_y < 0.0f) src.height = -src.height;

        Rectangle dst{x, y, dw, dh};
        Vector2 origin{dw * anchor_x, dh * anchor_y};
        unsigned char a = static_cast<unsigned char>(std::clamp(alpha, 0.0f, 1.0f) * 255.0f);
        DrawTexturePro(texture, src, dst, origin, rotation_rad * RAD2DEG, Color{255, 255, 255, a});
    }
};

inline bool parse_number_after(const std::string& s, size_t pos, float& out) {
    while (pos < s.size() && (s[pos] == ' ' || s[pos] == ':' || s[pos] == '\t' || s[pos] == '\n' || s[pos] == '\r')) pos++;
    size_t end = pos;
    while (end < s.size() && (std::isdigit(static_cast<unsigned char>(s[end])) || s[end] == '-' || s[end] == '.')) end++;
    if (end == pos) return false;
    out = std::strtof(s.c_str() + pos, nullptr);
    return true;
}

inline std::vector<Rectangle> parse_atlas_frames(const std::string& json) {
    std::vector<std::pair<std::string, Rectangle>> items;
    size_t frames_pos = json.find("\"frames\"");
    if (frames_pos == std::string::npos) return {};
    size_t outer_open = json.find('{', frames_pos);
    if (outer_open == std::string::npos) return {};
    size_t cur = outer_open + 1;

    while (cur < json.size()) {
        size_t q1 = json.find('"', cur);
        size_t close_outer = json.find('}', cur);
        if (q1 == std::string::npos || (close_outer != std::string::npos && close_outer < q1)) break;
        size_t q2 = json.find('"', q1 + 1);
        if (q2 == std::string::npos) break;
        std::string key = json.substr(q1 + 1, q2 - q1 - 1);

        size_t entry_open = json.find('{', q2);
        if (entry_open == std::string::npos) break;
        int depth = 1;
        size_t p = entry_open + 1;
        while (p < json.size() && depth > 0) {
            if (json[p] == '{') depth++;
            else if (json[p] == '}') depth--;
            p++;
        }
        size_t entry_close = p - 1;
        std::string entry = json.substr(entry_open, entry_close - entry_open + 1);

        size_t fkw = entry.find("\"frame\"");
        if (fkw != std::string::npos) {
            size_t fo = entry.find('{', fkw);
            size_t fc = entry.find('}', fo);
            if (fo != std::string::npos && fc != std::string::npos) {
                std::string block = entry.substr(fo, fc - fo + 1);
                float fx = 0, fy = 0, fw = 0, fh = 0;
                size_t px = block.find("\"x\""), py = block.find("\"y\""), pw = block.find("\"w\""), ph = block.find("\"h\"");
                if (px != std::string::npos) parse_number_after(block, px + 3, fx);
                if (py != std::string::npos) parse_number_after(block, py + 3, fy);
                if (pw != std::string::npos) parse_number_after(block, pw + 3, fw);
                if (ph != std::string::npos) parse_number_after(block, ph + 3, fh);
                if (fw > 0.0f && fh > 0.0f) items.push_back({key, Rectangle{fx, fy, fw, fh}});
            }
        }
        cur = entry_close + 1;
    }

    std::sort(items.begin(), items.end(), [](const auto& a, const auto& b) {
        return a.first < b.first;
    });
    std::vector<Rectangle> result;
    result.reserve(items.size());
    for (const auto& it : items) result.push_back(it.second);
    return result;
}

inline std::string parse_atlas_image(const std::string& json) {
    size_t meta = json.find("\"meta\"");
    if (meta == std::string::npos) return "";
    size_t img_k = json.find("\"image\"", meta);
    if (img_k == std::string::npos) return "";
    size_t colon = json.find(':', img_k);
    size_t q1 = json.find('"', colon);
    size_t q2 = json.find('"', q1 + 1);
    if (q1 == std::string::npos || q2 == std::string::npos) return "";
    return json.substr(q1 + 1, q2 - q1 - 1);
}

struct AssetBank {
    Font font{};
    bool has_font = false;
    std::unordered_map<std::string, Texture2D> textures;
    std::unordered_map<std::string, SpriteAtlas> atlases;
    std::unordered_map<std::string, Sound> sounds;
    std::unordered_map<std::string, Music> bgm;
    std::string active_bgm;
    bool muted = false;

    static std::string asset_path(const std::string& rel) {
#if defined(PLATFORM_ANDROID)
        return rel;
#else
        return "assets/" + rel;
#endif
    }

    void load_all() {
        std::string fpath = asset_path("fonts/ui_bold.ttf");
        font = LoadFontEx(fpath.c_str(), 48, nullptr, 0);
        if (font.texture.id != 0) {
            SetTextureFilter(font.texture, TEXTURE_FILTER_BILINEAR);
            has_font = true;
        }

        const std::pair<const char*, const char*> bitmaps[] = {
            {"bg_preload",   "sprites/bg_preload.png"},
            {"bg_preload_2", "sprites/bg_preload_2.png"},
            {"bg",           "sprites/bg.png"},
            {"bg_dark",      "sprites/bg_dark.png"},
            {"bg_shade",     "sprites/bg_shade.png"},
            {"cam_frame",    "sprites/cam/cam.png"},
            {"cam_flash",    "sprites/cam/cam-flash.png"},
            {"tv",           "sprites/tv.png"},
            {"chyron",       "sprites/chyron.png"},
            {"chyron2",      "sprites/chyron2.png"},
            {"chyron3",      "sprites/chyron3.png"},
            {"snow",         "sprites/snow.png"},
            {"laptop",       "sprites/laptop.png"},
            {"credits1",     "sprites/credits/credits0001.png"},
            {"credits2",     "sprites/credits/credits0002.png"},
            {"credits3",     "sprites/credits/credits0003.png"},
            {"credits4",     "sprites/credits/credits0004.png"},
            {"credits5",     "sprites/credits/credits0005.png"},
            {"credits6",     "sprites/credits/credits0006.png"},
            {"credits7",     "sprites/credits/credits0007.png"},
            {"credits8",     "sprites/credits/credits0008.png"},
        };
        for (const auto& [key, rel] : bitmaps) {
            std::string p = asset_path(rel);
            Texture2D tex = LoadTexture(p.c_str());
            if (tex.id != 0) {
                SetTextureFilter(tex, TEXTURE_FILTER_BILINEAR);
                textures[key] = tex;
            }
        }

        const std::pair<const char*, const char*> atlas_list[] = {
            {"body",             "sprites/peeps/body.json"},
            {"body_red",         "sprites/peeps/body_red.json"},
            {"face",             "sprites/peeps/face.json"},
            {"hat",              "sprites/peeps/hat.json"},
            {"hatguy",           "sprites/peeps/hatguy.json"},
            {"lovehat",          "sprites/peeps/lovehat.json"},
            {"lover_shirt",      "sprites/peeps/lover_shirt.json"},
            {"lover_panic",      "sprites/peeps/lover_panic.json"},
            {"hangry",           "sprites/peeps/hangry.json"},
            {"face_nervous",     "sprites/peeps/face_nervous.json"},
            {"face_snobby",      "sprites/peeps/face_snobby.json"},
            {"face_snobby_hmph", "sprites/peeps/face_snobby_hmph.json"},
            {"face_angry",       "sprites/peeps/face_angry.json"},
            {"face_murder",      "sprites/peeps/face_murder.json"},
            {"happy_weirdo",     "sprites/peeps/happy_weirdo.json"},
            {"gun",              "sprites/peeps/gun.json"},
            {"weapon_gun",       "sprites/peeps/weapon_gun.json"},
            {"weapon_axe",       "sprites/peeps/weapon_axe.json"},
            {"weapon_bat",       "sprites/peeps/weapon_bat.json"},
            {"weapon_shotgun",   "sprites/peeps/weapon_shotgun.json"},
            {"helping",          "sprites/peeps/helping.json"},
            {"peace",            "sprites/peeps/peace.json"},
            {"blood",            "sprites/peeps/blood.json"},
            {"gore",             "sprites/peeps/gore.json"},
            {"gore_bodies",      "sprites/peeps/gore_bodies.json"},
            {"cricket",          "sprites/misc/cricket.json"},
            {"candlelight",      "sprites/misc/candlelight.json"},
            {"lovers_watching",  "sprites/misc/lovers_watching.json"},
            {"preload_play",     "sprites/misc/preload_play.json"},
        };
        for (const auto& [key, rel] : atlas_list) {
            std::string jp = asset_path(rel);
            char* raw = LoadFileText(jp.c_str());
            if (!raw) continue;
            std::string text(raw);
            UnloadFileText(raw);
            if (text.size() >= 3 && static_cast<unsigned char>(text[0]) == 0xEF &&
                static_cast<unsigned char>(text[1]) == 0xBB &&
                static_cast<unsigned char>(text[2]) == 0xBF) {
                text = text.substr(3);
            }
            std::string img_name = parse_atlas_image(text);
            if (img_name.empty()) continue;
            std::string dir(rel);
            size_t slash = dir.rfind('/');
            std::string img_rel = (slash != std::string::npos) ? dir.substr(0, slash + 1) + img_name : img_name;
            std::string ip = asset_path(img_rel);
            Texture2D tex = LoadTexture(ip.c_str());
            if (tex.id == 0) continue;
            SetTextureFilter(tex, TEXTURE_FILTER_BILINEAR);
            SpriteAtlas atlas;
            atlas.texture = tex;
            atlas.frames = parse_atlas_frames(text);
            atlas.loaded = !atlas.frames.empty();
            atlases[key] = std::move(atlas);
        }

        const std::pair<const char*, const char*> sfx_list[] = {
            {"breaking_news", "sounds/breaking_news.ogg"},
            {"cam_snap",      "sounds/cam_snap.ogg"},
            {"crickets",      "sounds/crickets.ogg"},
            {"gun_cock",      "sounds/gun_cock.ogg"},
            {"gunshot",       "sounds/gunshot.ogg"},
            {"impact",        "sounds/impact.ogg"},
            {"peep_gasp",     "sounds/peep_gasp.ogg"},
            {"peep_hmph",     "sounds/peep_hmph.ogg"},
            {"peep_hngh",     "sounds/peep_hngh.ogg"},
            {"peep_huh",      "sounds/peep_huh.ogg"},
            {"scream",        "sounds/scream.ogg"},
            {"shotgun",       "sounds/shotgun.ogg"},
            {"shout",         "sounds/shout.ogg"},
            {"squeak",        "sounds/squeak.ogg"},
        };
        for (const auto& [key, rel] : sfx_list) {
            std::string sp = asset_path(rel);
            Sound snd = LoadSound(sp.c_str());
            if (snd.frameCount > 0) sounds[key] = snd;
        }

        const std::pair<const char*, const char*> bgm_list[] = {
            {"bg_park",      "sounds/bg_park.ogg"},
            {"bg_panic",     "sounds/bg_panic.ogg"},
            {"bg_creepy",    "sounds/bg_creepy.ogg"},
            {"bg_nighttime", "sounds/bg_nighttime.ogg"},
        };
        for (const auto& [key, rel] : bgm_list) {
            std::string bp = asset_path(rel);
            Music m = LoadMusicStream(bp.c_str());
            if (m.frameCount > 0) {
                m.looping = true;
                bgm[key] = m;
            }
        }
    }

    void unload_all() {
        for (auto& [k, t] : textures) UnloadTexture(t);
        for (auto& [k, a] : atlases) UnloadTexture(a.texture);
        for (auto& [k, s] : sounds) UnloadSound(s);
        for (auto& [k, m] : bgm) UnloadMusicStream(m);
        if (has_font) UnloadFont(font);
        textures.clear();
        atlases.clear();
        sounds.clear();
        bgm.clear();
    }

    void update_music() {
        if (!active_bgm.empty() && bgm.count(active_bgm)) {
            UpdateMusicStream(bgm[active_bgm]);
            SetMusicVolume(bgm[active_bgm], muted ? 0.0f : 0.72f);
        }
    }

    void play_sfx(const std::string& key, float vol = 1.0f) {
        if (muted) return;
        auto it = sounds.find(key);
        if (it != sounds.end()) {
            SetSoundVolume(it->second, std::clamp(vol, 0.0f, 1.0f));
            PlaySound(it->second);
        }
    }

    void play_bgm(const std::string& key, float vol = 0.72f) {
        stop_all_bgm();
        auto it = bgm.find(key);
        if (it != bgm.end()) {
            active_bgm = key;
            SetMusicVolume(it->second, muted ? 0.0f : std::clamp(vol, 0.0f, 1.0f));
            PlayMusicStream(it->second);
        }
    }

    void stop_all_bgm() {
        if (!active_bgm.empty() && bgm.count(active_bgm)) {
            StopMusicStream(bgm[active_bgm]);
        }
        active_bgm.clear();
    }

    void draw_text_centered(const char* text, float cx, float cy, float size, Color color) const {
        if (!has_font) {
            int w = MeasureText(text, static_cast<int>(size));
            DrawText(text, static_cast<int>(cx - w * 0.5f), static_cast<int>(cy - size * 0.5f), static_cast<int>(size), color);
            return;
        }
        Vector2 sz = MeasureTextEx(font, text, size, 1.0f);
        DrawTextEx(font, text, Vector2{cx - sz.x * 0.5f, cy - sz.y * 0.5f}, size, 1.0f, color);
    }

    void draw_tex(const char* key, float x, float y, Color tint = WHITE) const {
        auto it = textures.find(key);
        if (it != textures.end()) {
            DrawTexture(it->second, static_cast<int>(x), static_cast<int>(y), tint);
        }
    }
};
