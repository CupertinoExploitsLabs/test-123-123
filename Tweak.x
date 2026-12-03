#import <UIKit/UIKit.h>
#import <CoreText/CoreText.h>

#define FONT_DIR @"/var/jb/Library/Application Support/AppleGaramond"

static NSString *PSName(CGFloat weight, BOOL italic) {
    BOOL bold = weight >= UIFontWeightSemibold;
    BOOL light = weight <= UIFontWeightLight;
    if (bold && italic) return @"AppleGaramond-BoldItalic";
    if (bold) return @"AppleGaramond-Bold";
    if (italic && !light) return @"AppleGaramond-Italic";
    if (light && italic) return @"AppleGaramondLight-Italic";
    if (light) return @"AppleGaramondLight";
    return @"AppleGaramond";
}

static UIFont *G(UIFont *orig, CGFloat size, CGFloat weight, BOOL italic) {
    UIFont *f = [UIFont fontWithName:PSName(weight, italic) size:size];
    return f ?: orig;
}

%hook UIFont
+ (UIFont *)systemFontOfSize:(CGFloat)s { return G(%orig, s, UIFontWeightRegular, NO); }
+ (UIFont *)systemFontOfSize:(CGFloat)s weight:(UIFontWeight)w { return G(%orig, s, w, NO); }
+ (UIFont *)boldSystemFontOfSize:(CGFloat)s { return G(%orig, s, UIFontWeightBold, NO); }
+ (UIFont *)italicSystemFontOfSize:(CGFloat)s { return G(%orig, s, UIFontWeightRegular, YES); }
+ (UIFont *)preferredFontForTextStyle:(UIFontTextStyle)st {
    UIFont *o = %orig;
    return G(o, o.pointSize, UIFontWeightRegular, NO);
}
+ (UIFont *)preferredFontForTextStyle:(UIFontTextStyle)st compatibleWithTraitCollection:(UITraitCollection *)tc {
    UIFont *o = %orig;
    return G(o, o.pointSize, UIFontWeightRegular, NO);
}
%end

%ctor {
    NSArray *files = [[NSFileManager defaultManager] contentsOfDirectoryAtPath:FONT_DIR error:nil];
    for (NSString *n in files) {
        NSString *e = n.pathExtension.lowercaseString;
        if ([e isEqualToString:@"ttf"] || [e isEqualToString:@"otf"]) {
            NSURL *u = [NSURL fileURLWithPath:[FONT_DIR stringByAppendingPathComponent:n]];
            CTFontManagerRegisterFontsForURL((__bridge CFURLRef)u, kCTFontManagerScopeProcess, NULL);
        }
    }
    %init;
}
