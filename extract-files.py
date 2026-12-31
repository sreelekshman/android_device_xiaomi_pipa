#!/usr/bin/env -S PYTHONPATH=../../../tools/extract-utils python3
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

from extract_utils.main import (
    ExtractUtils,
    ExtractUtilsModule,
)
from extract_utils.fixups_blob import (
    blob_fixup,
    blob_fixups_user_type,
)
from extract_utils.fixups_lib import (
    lib_fixups,
    lib_fixups_user_type,
)

blob_fixups: blob_fixups_user_type = {
    "vendor/etc/init/init.batterysecret.rc": blob_fixup()
        .regex_replace(r".*seclabel u:r:batterysecret:s0\n", ""),
    "vendor/etc/libnfc-nci.conf": blob_fixup()
        .add_line_if_missing("LEGACY_MIFARE_READER=1"),
    "vendor/lib64/vendor.qti.hardware.camera.postproc@1.0-service-impl.so": blob_fixup()
        .binary_regex_replace(b"\x9A\x0A\x00\x94", b"\x1F\x20\x03\xD5"),
    "vendor/lib64/hw/camera.qcom.so": blob_fixup()
        .binary_regex_replace(
            b"\x73\x74\x5F\x6C\x69\x63\x65\x6E\x73\x65\x2E\x6C\x69\x63",
            b"\x63\x61\x6D\x65\x72\x61\x5F\x63\x6E\x66\x2E\x74\x78\x74",
        ),
    "vendor/lib64/camera/components/com.mi.node.watermark.so": blob_fixup()
        .add_needed("libpiex_shim.so"),
    (
        "vendor/lib64/libalAILDC.so",
        "vendor/lib64/libalLDC.so",
        "vendor/lib64/libalhLDC.so",
    ): blob_fixup()
        .clear_symbol_version("AHardwareBuffer_allocate")
        .clear_symbol_version("AHardwareBuffer_describe")
        .clear_symbol_version("AHardwareBuffer_lock")
        .clear_symbol_version("AHardwareBuffer_release")
        .clear_symbol_version("AHardwareBuffer_unlock"),
    (
        "vendor/lib64/libMIAIHDRhvx_interface.so",
        "vendor/lib64/libarcsoft_hdrplus_hvx_stub.so",
        "vendor/lib64/libarcsoft_super_night_raw.so",
        "vendor/lib64/libmialgo_rfs.so",
    ): blob_fixup()
        .clear_symbol_version("remote_handle_close")
        .clear_symbol_version("remote_handle_invoke")
        .clear_symbol_version("remote_handle_open")
        .clear_symbol_version("remote_handle64_close")
        .clear_symbol_version("remote_handle64_invoke")
        .clear_symbol_version("remote_handle64_open")
        .clear_symbol_version("remote_register_buf_attr"),
    (   
        "vendor/lib/libaudioroute_ext.so",
        "vendor/lib/hw/audio.primary.kona.so",
    ): blob_fixup()
        .replace_needed("libaudioroute.so", "libaudioroute-v34.so"),
    'system/framework/WfdCommon.jar': blob_fixup()
        .apktool_patch('blob-patches/WfdCommon.patch'),
    'system_ext/lib64/libwfdservice.so': blob_fixup()
        .replace_needed('android.media.audio.common.types-V4-cpp.so', 'android.media.audio.common.types-V5-cpp.so'),
    'vendor/bin/hw/android.hardware.biometrics.face-service.noth': blob_fixup()
        .replace_needed('libcamera2ndk_vendor.so', 'libcamera2ndk_vendor-v33.so'),
    'vendor/etc/init/init.mi_thermald.rc': blob_fixup()
        .regex_replace('.*seclabel u:r:mi_thermald:s0\n', ''),
    'vendor/etc/seccomp_policy/atfwd@2.0.policy': blob_fixup()
        .add_line_if_missing('gettid: 1'),
    'vendor/etc/seccomp_policy/codec2.vendor.base-arm.policy': blob_fixup()
        .regex_replace(r'mremap: arg3 == 3\n', 'mremap: arg3 == 3 || arg3 == MREMAP_MAYMOVE\n'),
    'vendor/etc/thermald-devices.conf': blob_fixup()
        .regex_replace('thermal-devfreq-0', 'gpu'),
    ('vendor/lib/libC2D2.so', 'vendor/lib/libc2d30_bltlib.so'): blob_fixup()
        .replace_needed('libgsl.so', 'libgsl_c2d.so'),
    'vendor/lib64/libcamera2ndk_vendor-v33.so': blob_fixup()
        .replace_needed('libstagefright_foundation.so', 'libstagefright_foundation-v33.so'),
    'vendor/lib64/libipebpsstriping.so': blob_fixup()
        .sig_replace('40 95 02 00 00 00 00 00 40 95 02 00 00 00 00 00', 'a4 95 02 00 00 00 00 00 a4 95 02 00 00 00 00 00')
        .sig_replace('a7 ca 41 79 e3 3f 00 32', 'b9 44 00 14 e3 3f 00 32')
        .sig_replace(
            '10 00 00 d0 11 92 41 f9 10 82 0c 91 20 02 1f d6' + ' 00' * 100,
            '10 00 00 d0 11 92 41 f9 10 82 0c 91 20 02 1f d6'
            'a7 ae c0 79 a5 c2 c0 79 ff 00 05 6b e7 c0 85 1a a5 4a c0 79'
            'ff 08 05 6b 2b 02 00 54 a5 aa 40 79 bf 3c 00 71 c1 00 00 54'
            'a5 ae c0 79 ff 08 05 6b 6c 00 00 54 05 04 80 52 e5 37 04 79'
            'a5 be 40 79 bf 3c 00 71 c1 00 00 54 a5 c2 c0 79 ff 08 05 6b'
            '6c 00 00 54 05 04 80 52 e5 3b 04 79 a7 ca 41 79 30 bb ff 17',
        ),
    'vendor/lib64/libstfaceunlockppl.so': blob_fixup()
        .sig_replace('fd 7b bd a9 fd 03 00 91 f3 53 01 a9 f4 03 00 aa f3 03 01 aa 40 84 02 b0', '00 00 80 52 c0 03 5f d6 1f 20 03 d5 1f 20 03 d5 1f 20 03 d5 1f 20 03 d5')
        .sig_replace('fd 7b bb a9 fd 03 00 91 f3 53 01 a9 a0 17 00 f9 5b c3 ff 97 a1 17 40 f9', '00 00 80 52 c0 03 5f d6 1f 20 03 d5 1f 20 03 d5 1f 20 03 d5 1f 20 03 d5')
        .sig_replace('01 8b 02 d0 21 80 66 39 01 00 00 b9 00 00 80 52 c0 03 5f d6', '21 00 80 52 01 00 00 b9 00 00 80 52 c0 03 5f d6 1f 20 03 d5'),
    'vendor/lib64/libril-qc-hal-qmi.so': blob_fixup()
        .binary_regex_replace(b'ro.product.vendor.device', b'ro.vendor.radio.midevice'),
    'vendor/lib64/libwvhidl.so': blob_fixup()
        .add_needed('libcrypto_shim.so'),
    'vendor/lib64/mediadrm/libwvdrmengine.so': blob_fixup()
        .add_needed('libcrypto_shim.so'),
    'vendor/lib64/sensors.ssc.so': blob_fixup()
        .sig_replace('f4 03 00 aa 15 01 80 52', 'f4 03 00 aa 35 00 80 52'),
    (
        'vendor/lib/libacdbloader.so',
        'vendor/lib/libadsprpc.so',
        'vendor/lib/libcdsprpc.so',
        'vendor/lib/libfastcvopt.so',
        'vendor/lib/libgsl.so',
        'vendor/lib/libgsl_c2d.so',
        'vendor/lib/libmdsprpc.so',
        'vendor/lib/libscveCommon.so',
        'vendor/lib/libsdsprpc.so',
        'vendor/lib/libvpplibrary.so',
        'vendor/lib/libwfdcommonutils_proprietary.so',
        'vendor/lib/libwfdutils_proprietary.so',
        'vendor/lib64/com.qti.feature2.anchorsync.so',
        'vendor/lib64/hw/vendor.qti.hardware.qteeconnector@1.0-impl.so',
        'vendor/lib64/libadsprpc.so',
        'vendor/lib64/libcdsprpc.so',
        'vendor/lib64/libcdsprpc_system.so',
        'vendor/lib64/libcpion.so',
        'vendor/lib64/libcvp2.so',
        'vendor/lib64/libcvpcpuRev_skel.so',
        'vendor/lib64/libfastcvopt.so',
        'vendor/lib64/libgsl.so',
        'vendor/lib64/lib-imsvtcore.so',
        'vendor/lib64/libkeymasterdeviceutils.so',
        'vendor/lib64/libmdsprpc.so',
        'vendor/lib64/libmialgoengine.so',
        'vendor/lib64/libmi_supernight_raw.so',
        'vendor/lib64/libQSEEComAPI.so',
        'vendor/lib64/librawnrv2_shared.so',
        'vendor/lib64/libscveCommon.so',
        'vendor/lib64/libsdsprpc.so',
        'vendor/lib64/libsecureui.so',
        'vendor/lib64/libspcom.so',
        'vendor/lib64/libvpplibrary.so',
    ): blob_fixup()
        .replace_needed('libion.so', 'libion_heaps.so'),
}  # fmt: skip


def lib_fixup_vendor_suffix(lib: str, partition: str, *args, **kwargs):
    return f'{lib}_{partition}' if partition == 'vendor' else None

lib_fixups: lib_fixups_user_type = {
    **lib_fixups,
    (
        'com.qualcomm.qti.dpm.api@1.0',
        'libmmosal',
        'vendor.qti.hardware.wifidisplaysession@1.0',
        'vendor.qti.imsrtpservice@3.0',
    ): lib_fixup_vendor_suffix,
}

namespace_imports = [
    'device/xiaomi/pipa',
    'hardware/qcom-caf/sm8250-6.12',
    'hardware/qcom-caf/wlan',
    'hardware/xiaomi',
    'hardware/qcom-caf/common/libqti-perfd-client',
    'vendor/qcom/opensource/commonsys-intf/display',
    'vendor/qcom/opensource/commonsys/display',
    'vendor/qcom/opensource/dataservices',
    'vendor/qcom/opensource/display',
    'vendor/xiaomi/pipa',
]

module = ExtractUtilsModule(
    'pipa',
    'xiaomi',
    blob_fixups=blob_fixups,
    lib_fixups=lib_fixups,
    namespace_imports=namespace_imports,
    add_firmware_proprietary_file=True,
)

if __name__ == '__main__':
    utils = ExtractUtils.device(module)
    utils.run()
