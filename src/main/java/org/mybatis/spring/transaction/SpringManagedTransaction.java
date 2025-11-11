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
package org.mybatis.spring.transaction;

import static org.springframework.util.Assert.notNull;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.apache.ibatis.transaction.Transaction;
import org.mybatis.logging.Logger;
import org.mybatis.logging.LoggerFactory;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * {@code SpringManagedTransaction} handles the lifecycle of a JDBC connection. It retrieves a connection from Spring's
 * transaction manager and returns it back to it when it is no longer needed.
 * <p>
 * If Spring's transaction handling is active it will no-op all commit/rollback/close calls assuming that the Spring
 * transaction manager will do the job.
 * <p>
 * If it is not it will behave like {@code JdbcTransaction}.
 *
 * @author Hunter Presnall
 * @author Eduardo Macarron
 */
public class SpringManagedTransaction implements Transaction {

  private static final Logger LOGGER = LoggerFactory.getLogger(SpringManagedTransaction.class);

  /**
   * 数据源，用于获取数据库连接
   */
  private final DataSource dataSource;

  /**
   * 数据库连接
   */
  private Connection connection;

  /**
   * 标识连接是否由Spring事务管理 如果为true，表示连接已经由Spring事务管理，不需要手动提交或回滚
   */
  private boolean isConnectionTransactional;

  /**
   * 连接的自动提交状态 当使用Spring事务时，MyBatis认为自动提交总是false， 因此需要检查此属性以避免不必要的提交/回滚操作
   */
  private boolean autoCommit;

  /**
   * 构造函数
   *
   * @param dataSource
   *          数据源，不能为空
   */
  public SpringManagedTransaction(DataSource dataSource) {
    notNull(dataSource, "No DataSource specified");
    this.dataSource = dataSource;
  }

  @Override
  public Connection getConnection() throws SQLException {
    if (this.connection == null) {
      openConnection();
    }
    return this.connection;
  }

  /**
   * Gets a connection from Spring transaction manager and discovers if this {@code Transaction} should manage
   * connection or let it to Spring.
   * <p>
   * It also reads autocommit setting because when using Spring Transaction MyBatis thinks that autocommit is always
   * false and will always call commit/rollback so we need to no-op that calls.
   * 从Spring事务管理器获取连接，并判断此事务是否应该管理连接或将其交给Spring管理 同时读取自动提交设置，因为在使用Spring事务时，MyBatis认为自动提交总是false，
   * 并且总是会调用commit/rollback，所以我们需要对这些调用进行no-op处理
   */
  private void openConnection() throws SQLException {
    // 通过Spring的DataSourceUtils获取连接，确保与Spring事务同步
    this.connection = DataSourceUtils.getConnection(this.dataSource);
    // 获取连接的自动提交状态
    this.autoCommit = this.connection.getAutoCommit();
    // 检查连接是否由Spring事务管理
    this.isConnectionTransactional = DataSourceUtils.isConnectionTransactional(this.connection, this.dataSource);

    LOGGER.debug(() -> "JDBC Connection [" + this.connection + "] will"
        + (this.isConnectionTransactional ? " " : " not ") + "be managed by Spring");
  }

  @Override
  public void commit() throws SQLException {
    // 只有在连接不为null、不由Spring事务管理且不是自动提交时才执行提交
    // 如果连接由Spring事务管理，则提交操作由Spring负责
    // 如果是自动提交，则数据库会自动提交，无需手动执行
    if (this.connection != null && !this.isConnectionTransactional && !this.autoCommit) {
      LOGGER.debug(() -> "Committing JDBC Connection [" + this.connection + "]");
      this.connection.commit();
    }
  }

  @Override
  public void rollback() throws SQLException {
    // 只有在连接不为null、不由Spring事务管理且不是自动提交时才执行回滚
    // 如果连接由Spring事务管理，则回滚操作由Spring负责
    // 如果是自动提交，则数据库会自动处理，无需手动执行
    if (this.connection != null && !this.isConnectionTransactional && !this.autoCommit) {
      LOGGER.debug(() -> "Rolling back JDBC Connection [" + this.connection + "]");
      this.connection.rollback();
    }
  }

  @Override
  public void close() throws SQLException {
    // 通过Spring的DataSourceUtils释放连接，
    // 如果连接由Spring事务管理，则不会真正关闭连接，而是将其返回到连接池
    DataSourceUtils.releaseConnection(this.connection, this.dataSource);
  }

  @Override
  public Integer getTimeout() throws SQLException {
    var holder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
    if (holder != null && holder.hasTimeout()) {
      return holder.getTimeToLiveInSeconds();
    }
    return null;
  }

}
