#import "KRImageExpandHandler.h"
#import <UIKit/UIKit.h>

@implementation KRImageExpandHandler

/**
 * 将 Kuikly commonAssets 的 SVG URL 解析为 iOS 预渲染的 PNG。
 *
 * Kuikly 传入的 URL 可能是 assets://common/icons/xxx.svg，
 * 也可能是 SDK 转换后的 file://.../xxx.svg；Xcode 打包后 PNG 可能平铺在
 * .app 根目录，也可能保留 common/icons/ 子目录。因此这里只按文件名
 * （lastPathComponent）在多个候选目录中查找，保证返回按钮与底部 Tab 图标稳定显示。
 */
- (nullable UIImage *)resolveImageForURL:(nullable NSString *)loadURL {
    if (loadURL.length == 0) return nil;

    NSString *cleanURL = [[loadURL componentsSeparatedByString:@"?"] firstObject];
    NSString *extension = [[cleanURL pathExtension] lowercaseString];
    if (extension.length > 0 &&
        ![extension isEqualToString:@"svg"] &&
        ![extension isEqualToString:@"png"]) {
        return nil;
    }

    NSString *base = [[cleanURL lastPathComponent] stringByDeletingPathExtension];
    if (base.length == 0) return nil;

    NSArray<NSString *> *directories = @[
        @"",                       // Xcode 平铺拷贝：.app/<name>.png
        @"common/icons",           // 完整目录结构：.app/common/icons/<name>.png
        @"Resources/common/icons", // folder reference 保留 Resources 前缀
        @"common",
        @"Resources/common"
    ];

    NSBundle *bundle = [NSBundle mainBundle];
    for (NSString *dir in directories) {
        NSString *filePath = dir.length == 0
            ? [bundle pathForResource:base ofType:@"png"]
            : [bundle pathForResource:base ofType:@"png" inDirectory:dir];
        if (filePath.length > 0) {
            UIImage *image = [UIImage imageWithContentsOfFile:filePath];
            if (image) return image;
        }
    }

    // 兜底：URL 本身是 file:// 且指向真实存在的 PNG
    if ([cleanURL hasPrefix:@"file://"]) {
        NSString *filePath = [[cleanURL substringFromIndex:7] stringByRemovingPercentEncoding];
        if ([filePath.pathExtension lowercaseString].length == 0 ||
            [[filePath.pathExtension lowercaseString] isEqualToString:@"png"]) {
            UIImage *image = [UIImage imageWithContentsOfFile:filePath];
            if (image) return image;
        }
    }

    static NSMutableSet *warned = nil;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{ warned = [NSMutableSet set]; });
    if (![warned containsObject:base]) {
        [warned addObject:base];
        NSLog(@"[Kuikly][Image] resource not found: %@ (base=%@)", loadURL, base);
    }
    return nil;
}

#pragma mark - KuiklyRenderComponentExpandProtocol

- (BOOL)hr_setImageWithUrl:(nullable NSString *)url forImageView:(UIImageView *)imageView {
    UIImage *image = [self resolveImageForURL:url];
    if (image) {
        imageView.image = image;
        return YES;
    }
    return NO;
}

- (BOOL)hr_setImageWithUrl:(nullable NSString *)url
               forImageView:(UIImageView *)imageView
                   complete:(ImageCompletionBlock)completeBlock {
    UIImage *image = [self resolveImageForURL:url];
    if (image) {
        if (completeBlock) {
            completeBlock(image, nil, [NSURL URLWithString:url ?: @""]);
        } else {
            imageView.image = image;
        }
        return YES;
    }
    return NO;
}

- (BOOL)hr_setImageWithUrl:(nonnull NSString *)loadURL
               imageParams:(NSDictionary * _Nullable)imageParams
                  complete:(ImageCompletionBlock)completeBlock {
    UIImage *image = [self resolveImageForURL:loadURL];
    if (image) {
        if (completeBlock) {
            completeBlock(image, nil, [NSURL URLWithString:loadURL]);
        }
        return YES;
    }
    return NO;
}

@end
