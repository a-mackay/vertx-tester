package com.example.starter

import io.vertx.core.AbstractVerticle
import io.vertx.core.Handler
import io.vertx.core.Promise
import io.vertx.core.Vertx

class MainVerticle : AbstractVerticle() {

  override fun start(startPromise: Promise<Void>) {
    vertx
      .apply { this.getOrCreateContext().exceptionHandler(MackayHandler()) }
      .apply { this.getOrCreateContext().exceptionHandler().also { println("Vertx Exception Handler is $it") } }
      .apply { methinks(this) }
//      .apply { this.getOrCreateContext().run { throw RuntimeException("heehee") } }
      .createHttpServer()
      .requestHandler { req ->
        req.response()
          .putHeader("content-type", "text/plain")
          .end("Hello from Vert.x!")
      }
      .listen(8888).onComplete { http ->
        if (http.succeeded()) {
          startPromise.complete()
          println("HTTP server started on port 8888")
        } else {
          startPromise.fail(http.cause());
        }
      }
  }

  private fun methinks(vertx: Vertx) {
    vertx.deployVerticle(PubSubVerticle()) { deployment ->
      if (deployment.succeeded()) {
        println("Verticle deployed: ${deployment.result()}")

        // Test failure case
        val fut1 = vertx.eventBus().request<String>("my.address", "fail")
        fut1.onComplete { asyncResult ->
          if (asyncResult.succeeded()) {
            println("2 Success: ${asyncResult.result().body()}")
          } else {
            println("2 Failed: ${asyncResult.cause().message}")
          }
        }

        // Test exception case
        val fut2 = vertx.eventBus().request<String>("my.address", "exception")
        fut2.onComplete { asyncResult ->
          if (asyncResult.succeeded()) {
            println("3 Success: ${asyncResult.result().body()}")
          } else {
            println("3 Failed: ${asyncResult.cause().message}")
          }
        }
      }
    }
  }
}

class MackayHandler : Handler<Throwable> {
  override fun handle(event: Throwable?) {
    println("MackayHandler: $event")
  }
}

class PubSubVerticle : AbstractVerticle() {
  override fun start() {
    vertx.eventBus().consumer<String>("my.address") { message ->
      val body = message.body()

      when (body) {
        "success" -> {
          message.reply("OK")
        }
        "fail" -> {
          message.fail(500, "Something went wrong")
        }
        "exception" -> {
          throw RuntimeException("Unexpected error!")
        }
        else -> {
          message.reply("Unknown command")
        }
      }
    }
  }
}
