#import "KuiklyRenderViewController.h"
#import <OpenKuiklyIOSRender/KuiklyRenderViewControllerBaseDelegator.h>
#import <OpenKuiklyIOSRender/KuiklyRenderContextProtocol.h>

@interface KuiklyRenderViewController () <KuiklyRenderViewControllerBaseDelegatorDelegate, UIGestureRecognizerDelegate>
@property (nonatomic, strong) KuiklyRenderViewControllerBaseDelegator *delegator;
@end

@implementation KuiklyRenderViewController

- (instancetype)initWithPageName:(NSString *)pageName pageData:(NSDictionary *)pageData {
    if (self = [super init]) {
        _delegator = [[KuiklyRenderViewControllerBaseDelegator alloc] initWithPageName:pageName
                                                                              pageData:pageData];
        _delegator.delegate = self;
    }
    return self;
}

- (void)viewDidLoad {
    [super viewDidLoad];
    self.view.backgroundColor = [UIColor systemBlueColor];
    [_delegator viewDidLoadWithView:self.view];
    [self.navigationController setNavigationBarHidden:YES animated:NO];
}

- (void)viewDidLayoutSubviews {
    [super viewDidLayoutSubviews];
    [_delegator viewDidLayoutSubviews];
}

- (void)viewWillAppear:(BOOL)animated {
    [super viewWillAppear:animated];
    [_delegator viewWillAppear];
    [self.navigationController setNavigationBarHidden:YES animated:NO];
    [self updateInteractivePopGesture];
}

- (void)viewDidAppear:(BOOL)animated {
    [super viewDidAppear:animated];
    [_delegator viewDidAppear];
    [self updateInteractivePopGesture];
}

/**
 * 隐藏导航栏时 UINavigationController 的交互式侧滑返回仍可使用，
 * 但需显式接管 delegate，并在根页面/转场期间禁止触发，避免与 Kuikly 内部横滑手势冲突。
 */
- (void)updateInteractivePopGesture {
    UINavigationController *nav = self.navigationController;
    if (!nav) return;
    UIScreenEdgePanGestureRecognizer *edge = nav.interactivePopGestureRecognizer;
    edge.delegate = self;
    edge.cancelsTouchesInView = NO;
    edge.enabled = nav.viewControllers.count > 1;
}

#pragma mark - UIGestureRecognizerDelegate

- (BOOL)gestureRecognizerShouldBegin:(UIGestureRecognizer *)gestureRecognizer {
    UINavigationController *nav = self.navigationController;
    if (!nav || nav.viewControllers.count <= 1) return NO;
    if (nav.transitionCoordinator != nil || self.isMovingFromParentViewController) return NO;
    return YES;
}

- (BOOL)gestureRecognizer:(UIGestureRecognizer *)gestureRecognizer
shouldRecognizeSimultaneouslyWithGestureRecognizer:(UIGestureRecognizer *)otherGestureRecognizer {
    // 允许 Kuikly 页面内横滑 Tab / 下拉刷新与系统边缘返回手势共存
    return YES;
}

- (void)viewWillDisappear:(BOOL)animated {
    [super viewWillDisappear:animated];
    [_delegator viewWillDisappear];
}

- (void)viewDidDisappear:(BOOL)animated {
    [super viewDidDisappear:animated];
    [_delegator viewDidDisappear];
}

#pragma mark - KuiklyRenderViewControllerBaseDelegatorDelegate

- (void)fetchContextCodeWithPageName:(NSString *)pageName
                     resultCallback:(KuiklyContextCodeCallback)callback {
    if (callback) {
        callback(@"shared", nil);
    }
}

- (UIView *)createLoadingView {
    UIView *view = [[UIView alloc] init];
    view.backgroundColor = [UIColor colorWithRed:0.29f green:0.61f blue:0.94f alpha:1.0f];
    return view;
}

- (UIView *)createErrorView {
    UIView *view = [[UIView alloc] init];
    view.backgroundColor = [UIColor whiteColor];
    return view;
}

- (NSDictionary<NSString *, NSObject *> *)contextPageData {
    return @{
        @"appId": @"1",
        @"sysLang": [[NSLocale preferredLanguages] firstObject] ?: @"zh-CN"
    };
}

- (void)onPageLoadComplete:(BOOL)isSucceed error:(NSError *)error mode:(KuiklyContextMode)mode {
    NSLog(@"[Kuikly] page load complete: succeed=%d error=%@", isSucceed, error);
}

- (void)onUnhandledException:(NSString *)exReason stack:(NSString *)callstackStr mode:(KuiklyContextMode)mode {
    NSLog(@"[Kuikly] unhandled exception: %@\n%@", exReason, callstackStr);
}

@end
