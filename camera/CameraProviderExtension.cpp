/*
 * Copyright (C) 2024 LibreMobileOS Foundation
 *
 * SPDX-License-Identifier: Apache-2.0
 */

#include "CameraProviderExtension.h"

#include <fstream>

#define TORCH_BRIGHTNESS "brightness"
#define TORCH_MAX_BRIGHTNESS "max_brightness"
#define TORCH_MAX_MILLIAMP 500
#define TORCH_STEP_MILLIAMP 5

static std::string kTorchLedPaths[] = {
        "/sys/class/leds/white:flash-0",
        "/sys/class/leds/white:flash-1",
};

/**
 * Write value to path and close file.
 */
template <typename T>
static void set(const std::string& path, const T& value) {
    std::ofstream file(path);
    file << value;
}

/**
 * Read value from the path and close file.
 */
template <typename T>
static T get(const std::string& path, const T& def) {
    std::ifstream file(path);
    T result;

    file >> result;
    return file.fail() ? def : result;
}

bool supportsTorchStrengthControlExt() {
    return true;
}

bool supportsSetTorchModeExt() {
    return false;
}

int32_t getTorchDefaultStrengthLevelExt() {
    return 80 / TORCH_STEP_MILLIAMP;
}

int32_t getTorchMaxStrengthLevelExt() {
    return 200 / TORCH_STEP_MILLIAMP;
}

static int32_t maxBrightness() {
    return get(kTorchLedPaths[0] + "/" + TORCH_MAX_BRIGHTNESS, 255);
}

int32_t getTorchStrengthLevelExt() {
    // We write same value in the both LEDs,
    // so get from one.
    auto brightness = get(kTorchLedPaths[0] + "/" + TORCH_BRIGHTNESS, 0);
    return brightness * TORCH_MAX_MILLIAMP / maxBrightness() / TORCH_STEP_MILLIAMP;
}

void setTorchStrengthLevelExt(int32_t torchStrength, bool enabled) {
    int32_t milliamp = enabled ? torchStrength * TORCH_STEP_MILLIAMP : 0;
    // Round up so the driver's 5 mA truncation lands exactly on the requested step.
    int32_t brightness = (milliamp * maxBrightness() + TORCH_MAX_MILLIAMP - 1) / TORCH_MAX_MILLIAMP;
    for (auto& path : kTorchLedPaths) {
        set(path + "/" + TORCH_BRIGHTNESS, brightness);
    }
}

void setTorchModeExt(bool enabled) {
    int32_t strength = getTorchDefaultStrengthLevelExt();
    setTorchStrengthLevelExt(enabled ? strength : 0, enabled);
}
