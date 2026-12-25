#import "AppDelegate.h"
#import "KuiklyRenderViewController.h"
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

    self.window = [[UIWindow alloc] initWithFrame:[UIScreen mainScreen].bounds];
    UINavigationController *nav = [[UINavigationController alloc] initWithRootViewController:
        [[KuiklyRenderViewController alloc] initWithPageName:@"Splash" pageData:@{}]];
    [nav setNavigationBarHidden:YES animated:NO];
    self.window.rootViewController = nav;
    [self.window makeKeyAndVisible];
    return YES;
}

@end
