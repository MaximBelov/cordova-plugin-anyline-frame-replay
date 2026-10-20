#import "AnylineFrameReplay.h"
#import <UIKit/UIKit.h>
#import <Anyline/Anyline.h>
#import <Anyline/ALFrameReplayCustomCamera.h>
#import <Anyline/ALFrameReplayCutoutSlideshowConfig.h>

@implementation AnylineFrameReplay

/// Replaces the device camera with the SDK's frame replay camera for every scan view created after this call. A relative image path
/// is resolved against the app's `www/assets` folder, the folder io-anyline-cordova initialises the SDK with on Android, where the SDK
/// prepends it; an absolute path is used as given.
- (void)set:(CDVInvokedUrlCommand *)command {
    id argument = command.arguments.count > 0 ? command.arguments[0] : nil;
    NSString *configString = [self jsonStringFrom:argument];
    __weak __typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        CDVPluginResult *result;
        NSError *error = nil;
        ALFrameReplayCutoutSlideshowConfig *config = configString
            ? [ALFrameReplayCutoutSlideshowConfig fromJSON:configString encoding:NSUTF8StringEncoding error:&error]
            : nil;
        if (config) {
            NSString *assetsRoot = [[[NSBundle mainBundle] bundlePath] stringByAppendingPathComponent:@"www/assets"];
            [ALFrameReplayCustomCamera setInstanceWithConfig:config imageLoader:^UIImage * _Nullable(NSString *imagePath) {
                NSString *fullPath = imagePath.isAbsolutePath ? imagePath : [assetsRoot stringByAppendingPathComponent:imagePath];
                return [UIImage imageWithContentsOfFile:fullPath];
            }];
            result = [CDVPluginResult resultWithStatus:CDVCommandStatus_OK];
        } else {
            NSString *message = error.localizedDescription ?: @"Invalid frame replay config";
            result = [CDVPluginResult resultWithStatus:CDVCommandStatus_ERROR messageAsString:message];
        }
        [weakSelf.commandDelegate sendPluginResult:result callbackId:command.callbackId];
    });
}

/// Brings the device camera back for the scan views created after this call.
- (void)clear:(CDVInvokedUrlCommand *)command {
    __weak __typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [ALFrameReplayCustomCamera clearInstance];
        [weakSelf.commandDelegate sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_OK] callbackId:command.callbackId];
    });
}

- (NSString *)jsonStringFrom:(id)argument {
    if ([argument isKindOfClass:[NSString class]]) {
        return argument;
    }
    if (![argument isKindOfClass:[NSDictionary class]]) {
        return nil;
    }
    NSData *data = [NSJSONSerialization dataWithJSONObject:argument options:0 error:nil];
    return data ? [[NSString alloc] initWithData:data encoding:NSUTF8StringEncoding] : nil;
}

@end
