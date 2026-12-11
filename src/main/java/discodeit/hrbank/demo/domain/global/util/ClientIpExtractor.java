package discodeit.hrbank.demo.domain.global.util;

import jakarta.servlet.http.HttpServletRequest;

public class ClientIpExtractor {
    private static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String UNKNOWN = "unknown";

    private ClientIpExtractor() {
        // 인스턴스화 방지
    }

    public static String extract(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }

        String ip = request.getHeader(HEADER_X_FORWARDED_FOR);
        if (ip != null && !ip.isBlank() && !UNKNOWN.equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }

        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr != null && !remoteAddr.isBlank()) ? remoteAddr : UNKNOWN;
    }
}
