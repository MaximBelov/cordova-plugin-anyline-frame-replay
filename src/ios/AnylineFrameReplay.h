#import <Foundation/Foundation.h>
#import "Cordova/CDVPlugin.h"

@interface AnylineFrameReplay : CDVPlugin

- (void)set:(CDVInvokedUrlCommand *)command;

- (void)clear:(CDVInvokedUrlCommand *)command;

@end
