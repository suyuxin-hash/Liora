package com.syx;

import dev.liora.anno.Api;
import dev.liora.anno.ApiMapping;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletRequest;


@Api
@ApiMapping("/hello")
public class HelloController {

    @ApiMapping
    public Mono<String> hello(HttpServletRequest request) {
        return Mono.deferContextual(ctx -> Mono.just(ctx.get("name")));
    }
}
