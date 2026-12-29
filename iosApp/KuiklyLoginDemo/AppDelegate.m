#import "AppDelegate.h"
#import "SceneDelegate.h"
#import "KRRouterHandler.h"
#import "KRImageExpandHandler.h"
#import <OpenKuiklyIOSRender/KuiklyRenderBridge.h>

@implementation AppDelegate

- (BOOL)application:(UIApplication *)application
didFinishLaunchingWithOptions:(NSDictionary *)launchOptions {
    // 注册 KRRouterProtocol，Kotlin 侧 openPage/closePage 会走这里
    [KRRouterHandler registerHandler];
    // 注册 SVG -> 3x PNG 图片适配（UIKit 不支持直接解码 SVG）
    [KuiklyRenderBridge registerComponentExpandHandler:[KRImageExpandHandler new]];

    // Window creation is handled by SceneDelegate on iOS 13+.
    return YES;
}

- (UISceneConfiguration *)application:(UIApplication *)application
configurationForConnectingSceneSession:(UISceneSession *)connectingSceneSession
                               options:(UISceneConnectionOptions *)options {
    UISceneConfiguration *configuration = [[UISceneConfiguration alloc] initWithName:@"Default Configuration"
                                                                        sessionRole:connectingSceneSession.role];
    // Explicitly bind SceneDelegate so iOS 15 instantiates it even when Info.plist lookup is skipped.
    configuration.delegateClass = [SceneDelegate class];
    return configuration;
}

@end
