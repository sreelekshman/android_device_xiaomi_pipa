/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

/*
 * libion for the 4.19 vendor blobs, on top of DMA-BUF heaps.
 *
 * The vendor blobs were built for the msm-4.19 ION driver, which the 6.12 kernel
 * no longer has. Its Qualcomm DMA-BUF heaps cover the same memory: translate
 * the msm ION heap IDs and flags the blobs pass to ion_alloc_fd() into
 * allocations from the matching /dev/dma_heap node.
 */

#define LOG_TAG "libion_heaps"

#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/ioctl.h>
#include <unistd.h>

#include <ion/ion.h>
#include <linux/dma-buf.h>
#include <linux/dma-heap.h>
#include <log/log.h>

namespace {

// msm-4.19 include/uapi/linux/msm_ion.h
constexpr unsigned int ION_SECURE_HEAP_ID = 9;
constexpr unsigned int ION_SECURE_DISPLAY_HEAP_ID = 10;
constexpr unsigned int ION_SPSS_HEAP_ID = 13;
constexpr unsigned int ION_SECURE_CARVEOUT_HEAP_ID = 14;
constexpr unsigned int ION_QSECOM_TA_HEAP_ID = 19;
constexpr unsigned int ION_ADSP_HEAP_ID = 22;
constexpr unsigned int ION_SYSTEM_HEAP_ID = 25;
constexpr unsigned int ION_USER_CONTIG_HEAP_ID = 26;
constexpr unsigned int ION_QSECOM_HEAP_ID = 27;
constexpr unsigned int ION_HEAP_ID_RESERVED = 31;

constexpr unsigned int ION_FLAG_CP_PIXEL = 1U << 19;
constexpr unsigned int ION_FLAG_CP_NON_PIXEL = 1U << 20;
constexpr unsigned int ION_FLAG_CP_CDSP = 1U << 29;

// The DMA-BUF heap that holds what the msm-4.19 ION heap |id| allocated from
// on kona, or nullptr when the 6.12 kernel has no counterpart.
const char* heap_name(unsigned int id, unsigned int flags) {
    switch (id) {
        case ION_SYSTEM_HEAP_ID:
            return (flags & ION_FLAG_CACHED) ? "qcom,system" : "qcom,system-uncached";
        case ION_SECURE_HEAP_ID:
            if (flags & ION_FLAG_CP_PIXEL) return "qcom,secure-pixel";
            if (flags & ION_FLAG_CP_NON_PIXEL) return "qcom,secure-non-pixel";
            return nullptr;
        case ION_SECURE_DISPLAY_HEAP_ID:
            return "qcom,display";
        case ION_SPSS_HEAP_ID:
            return "qcom,sp-hlos";
        case ION_SECURE_CARVEOUT_HEAP_ID:
            return (flags & ION_FLAG_CP_CDSP) ? "qcom,secure-cdsp" : nullptr;
        case ION_QSECOM_TA_HEAP_ID:
            return "qcom,qseecom-ta";
        case ION_ADSP_HEAP_ID:
            return "qcom,adsp";
        case ION_USER_CONTIG_HEAP_ID:
            return "qcom,user-contig";
        case ION_QSECOM_HEAP_ID:
            return (flags & ION_FLAG_CACHED) ? "qcom,qseecom" : "qcom,qseecom-uncached";
        default:
            return nullptr;
    }
}

int heap_alloc(const char* name, size_t len, int* out_fd) {
    char path[64];
    snprintf(path, sizeof(path), "/dev/dma_heap/%s", name);

    int heap_fd = TEMP_FAILURE_RETRY(open(path, O_RDONLY | O_CLOEXEC));
    if (heap_fd < 0) return -errno;

    struct dma_heap_allocation_data data = {
            .len = len,
            .fd_flags = O_RDWR | O_CLOEXEC,
    };
    int ret = TEMP_FAILURE_RETRY(ioctl(heap_fd, DMA_HEAP_IOCTL_ALLOC, &data));
    int err = errno;
    close(heap_fd);
    if (ret < 0) return -err;

    *out_fd = data.fd;
    return 0;
}

}  // namespace

// There is no ION device. Hand out a descriptor for the heap directory so
// callers that keep and close the "ION client" behave as before.
int ion_open() {
    int fd = TEMP_FAILURE_RETRY(open("/dev/dma_heap", O_RDONLY | O_DIRECTORY | O_CLOEXEC));
    if (fd < 0) {
        ALOGE("open /dev/dma_heap failed: %s", strerror(errno));
        return -errno;
    }
    return fd;
}

int ion_close(int fd) {
    if (close(fd) < 0) return -errno;
    return 0;
}

int ion_alloc_fd(int /* fd */, size_t len, size_t /* align */, unsigned int heap_mask,
                 unsigned int flags, int* handle_fd) {
    if (handle_fd == nullptr) return -EINVAL;

    // msm ION tries the heaps in the mask from the highest ID down.
    int ret = -ENODEV;
    for (int id = ION_HEAP_ID_RESERVED - 1; id >= 0; id--) {
        if (!(heap_mask & (1U << id))) continue;

        const char* name = heap_name(id, flags);
        if (name == nullptr) continue;

        ret = heap_alloc(name, len, handle_fd);
        if (ret == 0) return 0;
    }

    ALOGE("ion_alloc_fd(len=%zu, heap_mask=0x%x, flags=0x%x) failed: %s", len, heap_mask, flags,
          strerror(-ret));
    return ret;
}

int ion_sync_fd(int /* fd */, int handle_fd) {
    struct dma_buf_sync sync = {.flags = DMA_BUF_SYNC_START | DMA_BUF_SYNC_RW};
    if (TEMP_FAILURE_RETRY(ioctl(handle_fd, DMA_BUF_IOCTL_SYNC, &sync)) < 0) return -errno;
    sync.flags = DMA_BUF_SYNC_END | DMA_BUF_SYNC_RW;
    if (TEMP_FAILURE_RETRY(ioctl(handle_fd, DMA_BUF_IOCTL_SYNC, &sync)) < 0) return -errno;
    return 0;
}

// The handle based interface of pre-4.12 ION has no DMA-BUF heap equivalent.
int ion_alloc(int, size_t, size_t, unsigned int, unsigned int, ion_user_handle_t*) {
    return -ENOTTY;
}

int ion_free(int, ion_user_handle_t) {
    return -ENOTTY;
}

int ion_map(int, ion_user_handle_t, size_t, int, int, off_t, unsigned char**, int*) {
    return -ENOTTY;
}

int ion_share(int, ion_user_handle_t, int*) {
    return -ENOTTY;
}

int ion_import(int, int, ion_user_handle_t*) {
    return -ENOTTY;
}

int ion_query_heap_cnt(int, int*) {
    return -ENOTTY;
}

int ion_query_get_heaps(int, int, void*) {
    return -ENOTTY;
}

int ion_is_legacy(int) {
    return 0;
}

int ion_is_using_modular_heaps(int) {
    return 0;
}
