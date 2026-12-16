package com.murder.designer.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA 前端路由回退：将 Vue Router 的前端路由转发到静态 index.html，
 * 保证刷新 /compare、/preview/{id} 等路径时不出现 404。
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/preview/{id}", "/compare", "/comparisons"})
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
