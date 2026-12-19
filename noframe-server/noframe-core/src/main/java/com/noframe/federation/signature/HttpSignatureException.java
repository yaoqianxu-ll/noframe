package com.noframe.federation.signature;

/**
 * HTTP Signature 验签失败（缺头、算法不支持、摘要不匹配、公钥获取失败、签名不正确等）。
 * 上层据此返回 401。
 */
public class HttpSignatureException extends RuntimeException {

    public HttpSignatureException(String message) {
        super(message);
    }

    public HttpSignatureException(String message, Throwable cause) {
        super(message, cause);
    }
}
