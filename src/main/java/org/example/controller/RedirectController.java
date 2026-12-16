package org.example.controller;


import lombok.RequiredArgsConstructor;
import org.example.service.LinkService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
public class RedirectController {
    private final LinkService linkService;

    @GetMapping("/{shortUri}")
    public void restoreUrl(@PathVariable String shortUri,HttpServletResponse response)throws IOException{
        linkService.restoreUrl(shortUri,response);
}
}
