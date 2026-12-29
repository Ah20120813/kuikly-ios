#import "SceneDelegate.h"
#import "KuiklyRenderViewController.h"

@implementation SceneDelegate

- (void)scene:(UIScene *)scene
willConnectToSession:(UISceneSession *)session
      options:(UISceneConnectionOptions *)connectionOptions {
    // iOS 27 requires scene lifecycle adoption; AppDelegate registers handlers in
    // didFinishLaunchingWithOptions, which runs before this method.
    self.window = [[UIWindow alloc] initWithWindowScene:(UIWindowScene *)scene];
    // Avoid a black flash/black screen if the Kuikly view has not rendered yet.
    self.window.backgroundColor = [UIColor colorWithRed:0.29f green:0.61f blue:0.94f alpha:1.0f];
    UINavigationController *nav = [[UINavigationController alloc] initWithRootViewController:
        [[KuiklyRenderViewController alloc] initWithPageName:@"Splash" pageData:@{}]];
    [nav setNavigationBarHidden:YES animated:NO];
    self.window.rootViewController = nav;
    [self.window makeKeyAndVisible];
}

@end
