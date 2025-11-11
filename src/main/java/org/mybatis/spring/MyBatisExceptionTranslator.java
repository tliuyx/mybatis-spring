/*
 * Copyright 2010-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.mybatis.spring;

import java.sql.SQLException;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import javax.sql.DataSource;

import org.apache.ibatis.exceptions.PersistenceException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.support.PersistenceExceptionTranslator;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.support.SQLErrorCodeSQLExceptionTranslator;
import org.springframework.jdbc.support.SQLExceptionTranslator;
import org.springframework.transaction.TransactionException;

/**
 * Default exception translator.
 * <p>
 * Translates MyBatis SqlSession returned exception into a Spring {@code DataAccessException} using Spring's
 * {@code SQLExceptionTranslator} Can load {@code SQLExceptionTranslator} eagerly or when the first exception is
 * translated.
 *
 * @author Eduardo Macarron
 */
public class MyBatisExceptionTranslator implements PersistenceExceptionTranslator {

  /**
   * SQLExceptionTranslator的供应器，用于延迟初始化
   */
  private final Supplier<SQLExceptionTranslator> exceptionTranslatorSupplier;

  /**
   * SQLExceptionTranslator实例，用于将SQLException转换为Spring的DataAccessException
   */
  private SQLExceptionTranslator exceptionTranslator;

  /**
   * 可重入锁，用于确保异常转换器的线程安全初始化
   */
  private ReentrantLock lock = new ReentrantLock();

  /**
   * Creates a new {@code PersistenceExceptionTranslator} instance with {@code SQLErrorCodeSQLExceptionTranslator}.
   *
   * @param dataSource
   *          DataSource to use to find metadata and establish which error codes are usable.
   * @param exceptionTranslatorLazyInit
   *          if true, the translator instantiates internal stuff only the first time will have the need to translate
   *          exceptions. 使用SQLErrorCodeSQLExceptionTranslator创建一个新的PersistenceExceptionTranslator实例 可以选择是否延迟初始化异常转换器
   */
  public MyBatisExceptionTranslator(DataSource dataSource, boolean exceptionTranslatorLazyInit) {
    this(() -> new SQLErrorCodeSQLExceptionTranslator(dataSource), exceptionTranslatorLazyInit);
  }

  /**
   * Creates a new {@code PersistenceExceptionTranslator} instance with specified {@code SQLExceptionTranslator}.
   *
   * @param exceptionTranslatorSupplier
   *          Supplier for creating a {@code SQLExceptionTranslator} instance
   * @param exceptionTranslatorLazyInit
   *          if true, the translator instantiates internal stuff only the first time will have the need to translate
   *          exceptions.
   *
   * @since 2.0.3 使用指定的SQLExceptionTranslator创建一个新的PersistenceExceptionTranslator实例 可以选择是否延迟初始化异常转换器
   */
  public MyBatisExceptionTranslator(Supplier<SQLExceptionTranslator> exceptionTranslatorSupplier,
      boolean exceptionTranslatorLazyInit) {
    this.exceptionTranslatorSupplier = exceptionTranslatorSupplier;
    // 如果不启用延迟初始化，则立即初始化异常转换器
    if (!exceptionTranslatorLazyInit) {
      this.initExceptionTranslator();
    }
  }

  /**
   * 如果可能，将异常转换为Spring的DataAccessException
   *
   * @param e
   *          要转换的运行时异常
   *
   * @return 转换后的DataAccessException，如果无法转换则返回null
   */
  @Override
  public DataAccessException translateExceptionIfPossible(RuntimeException e) {
    // 只处理PersistenceException类型的异常
    if (e instanceof PersistenceException) {
      // Batch exceptions come inside another PersistenceException
      // recursion has a risk of infinite loop so better make another if
      var msg = e.getMessage();
      // 处理嵌套的PersistenceException
      if (e.getCause() instanceof PersistenceException) {
        e = (PersistenceException) e.getCause();
        if (msg == null) {
          msg = e.getMessage();
        }
      }
      // 如果是SQLException，则使用SQLExceptionTranslator进行转换
      if (e.getCause() instanceof SQLException) {
        // 初始化异常转换器（如果尚未初始化）
        this.initExceptionTranslator();
        var task = e.getMessage() + "\n";
        var se = (SQLException) e.getCause();
        // 使用SQLExceptionTranslator进行转换
        var dae = this.exceptionTranslator.translate(task, null, se);
        // 如果转换成功则返回转换后的异常，否则返回未分类的SQL异常
        return dae != null ? dae : new UncategorizedSQLException(task, null, se);
      }
      // 如果是TransactionException，则直接抛出
      if (e.getCause() instanceof TransactionException) {
        throw (TransactionException) e.getCause();
      }
      // 其他情况返回MyBatis系统异常
      return new MyBatisSystemException(msg, e);
    }
    // 非PersistenceException类型的异常不处理
    return null;
  }

  /**
   * Initializes the internal translator reference. 初始化内部的异常转换器引用 使用可重入锁确保线程安全，避免重复初始化
   */
  private void initExceptionTranslator() {
    // 获取锁
    lock.lock();
    try {
      // 双重检查确保只初始化一次
      if (this.exceptionTranslator == null) {
        this.exceptionTranslator = exceptionTranslatorSupplier.get();
      }
    } finally {
      // 释放锁
      lock.unlock();
    }
  }

}
