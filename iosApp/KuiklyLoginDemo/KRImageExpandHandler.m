#import "KRImageExpandHandler.h"
#import <UIKit/UIKit.h>

@implementation KRImageExpandHandler

// 协议要求实现；带 imageParams 的完成回调方法优先被调用，此处仅兜底返回 NO
- (BOOL)hr_setImageWithUrl:(nullable NSString *)url forImageView:(UIImageView *)imageView {
    return NO;
}

- (BOOL)hr_setImageWithUrl:(nonnull NSString *)loadURL
               imageParams:(NSDictionary * _Nullable)imageParams
                  complete:(ImageCompletionBlock)completeBlock {
    if (loadURL.length == 0) {
        return NO;
    }
    NSString *ext = [[loadURL pathExtension] lowercaseString];
    if (![ext isEqualToString:@"svg"]) {
        // 非 SVG 资源交给 Kuikly SDK 默认逻辑（本地 PNG / 网络图片）
        return NO;
    }

    NSString *base = [loadURL substringToIndex:loadURL.length - ext.length - 1];
    NSString *pngURL = [base stringByAppendingString:@".png"];
    NSString *filePath = nil;

    if ([pngURL hasPrefix:@"file://"]) {
        filePath = [[pngURL substringFromIndex:7] stringByRemovingPercentEncoding];
        if (![[NSFileManager defaultManager] fileExistsAtPath:filePath]) {
            filePath = nil;
        }
    } else {
        NSString *relative = pngURL;
        if ([relative hasPrefix:@"assets://"]) {
            relative = [relative substringFromIndex:@"assets://".length];
        }
        NSString *name = [[relative lastPathComponent] stringByDeletingPathExtension];
        NSString *dir = [relative stringByDeletingLastPathComponent];
        filePath = [[NSBundle mainBundle] pathForResource:name ofType:@"png" inDirectory:dir];
        if (filePath == nil) {
            filePath = [[NSBundle mainBundle] pathForResource:name ofType:@"png"];
        }
    }

    UIImage *image = filePath ? [UIImage imageWithContentsOfFile:filePath] : nil;
    if (completeBlock) {
        NSError *error = image ? nil : [NSError errorWithDomain:@"KRImageExpandHandler"
                                                            code:404
                                                        userInfo:@{NSLocalizedDescriptionKey: @"SVG 对应的 PNG 资源未找到"}];
        completeBlock(image, error, [NSURL URLWithString:pngURL]);
    }
    return YES;
}

@end
