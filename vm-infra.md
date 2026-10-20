# 虚拟机中间件信息（tjxt-init）

> 记录日期：2026-10-14
> 虚拟机：VMware `tjxt-init`（CentOS 7），IP **192.168.150.101**（VMnet8 网段，本机在 150 网段的 IP 为 192.168.150.1）

## 中间件账号密码一览

| 中间件 | 端口 | 账号 | 密码 | 备注 |
|---|---|---|---|---|
| MySQL | 3306 | root | 123 | 数据库见下方列表 |
| Redis | 6379 | — | 123456 | 单机模式 |
| RabbitMQ | 5672 | admin | 123456 | 已安装 `x-delayed-message` 插件 |
| Nacos | 8848 | — | 无认证 | 控制台：http://192.168.150.101:8848/nacos |
| Elasticsearch | 9200 | — | 无认证 | 课程索引名：`course` |
| xxl-job admin | 18081 | — | accessToken: `default_token` | 控制台：http://192.168.150.101:18081/xxl-job-admin（**注意不是 8080**；后台登录账号未知，需要时问） |
| Seata | 8881 | — | — | **未注册到 Nacos**，客户端走 grouplist 直连 |
| SSH | 22 | root | （待补充） | 需要时向本人确认 |

## Nacos 命名空间

| 用途 | 命名空间 | Group |
|---|---|---|
| 配置中心 | public（不填） | DEFAULT_GROUP |
| 注册中心（discovery） | `f923fb34-cb0a-4c06-8fca-ad61ea61a3f0` | DEFAULT_GROUP |

- 配置中心共 **20 个配置**：8 个 `shared-*.yaml` 共享配置 + 12 个 `<服务名>.yaml` 服务配置，本地源文件在 [nacos-configs/](nacos-configs/) 目录
- xxl-job 执行器端口（本地同机运行，必须各不相同）：course 8880、pay 8881、trade 8882、exam 8883、data 8884

## MySQL 数据库

各微服务对应数据库（均位于 192.168.150.101:3306）：

| 服务 | 库名 |
|---|---|
| auth-service | tj_auth |
| user-service | tj_user |
| message-service | tj_message |
| media-service | tj_media |
| course-service | tj_course |
| search-service | tj_search |
| learning-service | tj_learning |
| pay-service | tj_pay |
| trade-service | tj_trade |
| exam-service | tj_exam |
| data-service | tj_data |

## 其他说明

- 微信支付商户密钥（课程自带）已失效，pay-service 本地配置 `tj.pay.wx.enable: false` 禁用了微信支付；支付宝沙箱密钥仍为课程自带
- 腾讯云 COS/VOD（media-service）与阿里云短信（message-service）的密钥为课程自带，在各自服务的 Nacos 配置中
- 本机启动服务记得带 `-Dfile.encoding=UTF-8`（详见项目记忆：本地启动方案）




## 构建指令

1、Elasticsearch

docker run -d --name es --restart=always -p 9200:9200 -p 9300:9300 -e "ES_JAVA_OPTS=-Xms512m -Xmx512m" -e "discovery.type=single-node" -e "http.cors.enabled=true" -e "http.cors.allow-origin=*" -v /usr/local/src/es/data:/usr/share/elasticsearch/data -v /usr/local/src/es/plugins:/usr/share/elasticsearch/plugins elasticsearch:7.12.1

2、xxl‑job

docker run -d --name xxl-job --restart=always -p 18081:8080 -e TZ=Asia/Shanghai -e PARAMS="--spring.datasource.url=jdbc:mysql://192.168.150.101:3306/xxl_job?useUnicode=true&characterEncoding=UTF-8&autoReconnect=true&serverTimezone=Asia/Shanghai" xxl-job-admin:2.4.0

3、seata

docker run -d --name seata --restart=always -p 8881:8880 -e SEATA_PORT=8880 -e SEATA_IP=192.168.150.101 -e SEATA_CONFIG_NAME=file:/root/seata-config/registry -e SEATA_CONFIG_NAME=file:/root/seata-config/config seata:1.4.2

4、nacos

docker run -d --name nacos --hostname nacos -p 8848:8848 -p 9848:9848 -e MODE=standalone -v /usr/local/src/nacos/data:/home/nacos/data nacos/nacos-server:v2.2.3-slim

5、rabbitmq

docker run -d --name mq --hostname my-rabbit -p 15672:15672 -p 5672:5672 -v mq-plugins:/plugins -v /usr/local/src/rabbitmq/data:/var/lib/rabbitmq -e RABBITMQ_DEFAULT_USER=admin -e RABBITMQ_DEFAULT_PASS=123456 rabbitmq:3.8-management

6、gogs

docker run -d --name gogs -p 10880:3000 -p 10022:22 -v /usr/local/src/gogs/data:/data --restart always gogs/gogs

7、redis

docker run -d --name redis -p 6379:6379 -v /usr/local/src/redis/data:/data redis:6 --requirepass '123456' --appendonly yes

8、mysql

docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD='123456' -v /usr/local/src/mysql/conf:/etc/mysql/conf.d -v /usr/local/src/mysql/data:/var/lib/mysql mysql:8.0



## Docker 挂载点
=== /es ===
/usr/local/src/es/data -> /usr/share/elasticsearch/data
/usr/local/src/es/plugins -> /usr/share/elasticsearch/plugins

=== /xxljob ===
/usr/local/src/xxl-job/logs -> /data/applogs

=== /seata ===

=== /nacos ===
/usr/local/src/nacos/data -> /home/nacos/data

=== /mq ===
/var/lib/docker/volumes/mq‑plugins/_data -> /plugins
/var/lib/docker/volumes/c3ee89ed27cbfa33d062b0b2c810b79654c96aa5b7e85435b07719c0c3b96904/_data -> /var/lib/rabbitmq

=== /gogs ===
/usr/local/src/gogs -> /data
/var/lib/docker/volumes/b4e492bdb4823fc83a263303cca4ac012967669cc6a599de2d6af11fd54a877/_data -> /backup

=== /redis ===
/usr/local/src/redis/data -> /data

=== /mysql ===
/usr/local/src/mysql/conf -> /etc/mysql/conf.d
/usr/local/src/mysql/data -> /var/lib/mysql

=== /jenkins ===
/usr/bin/docker -> /usr/bin/docker
/usr/local/src/jenkins -> /var/jenkins_home
/var/run/docker.sock -> /var/run/docker.sock
