#import "KRShakeModule.h"
#import <CoreMotion/CoreMotion.h>
#import <math.h>

@interface KRShakeModule ()

@property (nonatomic, strong) CMMotionManager *motionManager;
@property (nonatomic, copy, nullable) KuiklyRenderCallback shakeCallback;
@property (nonatomic, assign) NSTimeInterval lastShakeTime;
@property (nonatomic, assign) BOOL initialized;
@property (nonatomic, assign) double lastX;
@property (nonatomic, assign) double lastY;
@property (nonatomic, assign) double lastZ;

@end

@implementation KRShakeModule

#pragma mark - KRBaseModule

- (void)startShake:(NSDictionary *)args {
    self.shakeCallback = args[KR_CALLBACK_KEY];
    if (self.motionManager.isAccelerometerActive) {
        return;
    }
    CMMotionManager *mgr = [[CMMotionManager alloc] init];
    mgr.accelerometerUpdateInterval = 0.05;
    self.motionManager = mgr;
    if (!mgr.isAccelerometerAvailable) {
        return;
    }
    __weak typeof(self) weakSelf = self;
    [mgr startAccelerometerUpdatesToQueue:[NSOperationQueue mainQueue]
                              withHandler:^(CMAccelerometerData * _Nullable data, NSError * _Nullable error) {
        if (!data || error) {
            return;
        }
        [weakSelf handleAcceleration:data.acceleration];
    }];
}

- (void)stopShake:(NSDictionary *)args {
    [self.motionManager stopAccelerometerUpdates];
    self.motionManager = nil;
    self.shakeCallback = nil;
    self.initialized = NO;
}

#pragma mark - Shake Detection

- (void)handleAcceleration:(CMAcceleration)acc {
    double delta = fabs(acc.x - self.lastX) + fabs(acc.y - self.lastY) + fabs(acc.z - self.lastZ);
    self.lastX = acc.x;
    self.lastY = acc.y;
    self.lastZ = acc.z;
    if (!self.initialized) {
        self.initialized = YES;
        return;
    }
    NSTimeInterval now = [[NSDate date] timeIntervalSince1970];
    // CMAcceleration 单位是 G，2.6G ≈ 25.5 m/s²，与 Android 阈值一致
    if (delta > 2.6 && now - self.lastShakeTime > 0.8) {
        self.lastShakeTime = now;
        if (self.shakeCallback) {
            self.shakeCallback(@{ @"shaken": @1 });
        }
    }
}

- (void)dealloc {
    [self.motionManager stopAccelerometerUpdates];
}

@end
