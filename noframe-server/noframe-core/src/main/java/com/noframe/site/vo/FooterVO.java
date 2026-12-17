package com.noframe.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Footer 动态配置。
 */
@Data
@Schema(description = "Footer 配置")
public class FooterVO {

    private String siteName;

    private String copyrightOwner;

    private String copyrightYear;

    private String copyrightStatement;

    private String poweredBy;

    private Boolean showCopyright;

    private String icpNumber;

    private String icpLink;

    private Boolean showIcp;

    private String policeNumber;

    private String policeLink;

    private Boolean showPolice;

    private List<SocialLink> socialLinks;

    private String footerExtra;

    @Data
    @Schema(description = "社交平台链接")
    public static class SocialLink {
        private String name;
        private String url;
    }
}
