package com.syx;

import dev.liora.anno.Api;
import dev.liora.anno.ApiMapping;
import dev.liora.anno.Param;
import reactor.core.publisher.Mono;



@Api
@ApiMapping("/hello")
public class HelloController {

    @ApiMapping
    public Mono<String> hello(@Param("name") String name) {
        return Mono.deferContextual(ctx -> Mono.just(ctx.get("name") + " " + name));
    }

    @ApiMapping("/2")
    public Mono<User> hello2() {
        User user = new User();
        user.setName("syx");
        user.setAge(20);
        return Mono.just(user);
    }

    @ApiMapping("/3")
    public Mono<User> hello3(User user) {
        System.out.println(user);
        return Mono.just(user);
    }
}
