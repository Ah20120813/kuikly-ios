#import "KRRouterHandler.h"
#import "KuiklyRenderViewController.h"
#import <OpenKuiklyIOSRender/KRRouterModule.h>

@implementation KRRouterHandler

+ (void)registerHandler {
    [KRRouterModule registerRouterHandler:[self new]];
}

#pragma mark - KRRouterProtocol

- (void)openPageWithName:(NSString *)pageName
                pageData:(NSDictionary *)pageData
              controller:(UIViewController *)controller {
    KuiklyRenderViewController *vc =
        [[KuiklyRenderViewController alloc] initWithPageName:pageName pageData:pageData];
    [controller.navigationController pushViewController:vc animated:YES];
}

- (void)closePage:(UIViewController *)controller {
    [controller.navigationController popViewControllerAnimated:YES];
}

@end
