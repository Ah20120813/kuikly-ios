#import <Foundation/Foundation.h>
#import <OpenKuiklyIOSRender/KuiklyRenderBridge.h>

NS_ASSUME_NONNULL_BEGIN

/// 将共享 assets 中的 SVG 图标映射到 iOS 预渲染的 3x PNG（UIKit 不支持直接解码 SVG）
@interface KRImageExpandHandler : NSObject <KuiklyRenderComponentExpandProtocol>

@end

NS_ASSUME_NONNULL_END
