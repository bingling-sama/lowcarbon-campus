# UML 建模

低碳校园资源循环流转桌面系统

版本：v1.0（迭代 1）

> 图表采用 PlantUML 描述，可在支持 PlantUML 的编辑器中渲染为图（如 IDEA 插件、VS Code 插件、在线 plantuml.com）。

---

## 1. 用例图

```plantuml
@startuml
left to right direction
actor "普通学生用户" as Student
actor "系统管理员" as Admin

rectangle "低碳校园资源循环流转系统" {
  usecase "注册/登录" as UC1
  usecase "发布/修改/下架物品" as UC2
  usecase "物品检索与筛选" as UC3
  usecase "收藏物品" as UC4
  usecase "发起沟通/流转记录" as UC5
  usecase "互相评价" as UC6
  usecase "查看数据统计" as UC7
  usecase "用户管理" as UC8
  usecase "违规物品下架" as UC9
  usecase "类别维护" as UC10
}

Student --> UC1
Student --> UC2
Student --> UC3
Student --> UC4
Student --> UC5
Student --> UC6
Student --> UC7

Admin --> UC1
Admin --> UC7
Admin --> UC8
Admin --> UC9
Admin --> UC10
@enduml
```

## 2. 类图

```plantuml
@startuml

enum UserRole {
  STUDENT
  ADMIN
}
enum ItemCategory {
  TEXTBOOK
  DIGITAL
  SPORTS
  DAILY
  OTHER
}
enum ItemStatus {
  AVAILABLE
  RESERVED
  TRADED
  REMOVED
}

class User {
  - Long id
  - String username
  - String passwordHash
  - String salt
  - String nickname
  - UserRole role
  - double creditScore
  - String createdAt
  + getId() : Long
  + getUsername() : String
  + getPasswordHash() : String
  + getSalt() : String
  + getNickname() : String
  + getRole() : UserRole
  + getCreditScore() : double
  + isAdmin() : boolean
  + withId(long) : User
}

class Item {
  - Long id
  - Long ownerId
  - String name
  - ItemCategory category
  - String description
  - double price
  - ItemStatus status
  - String tags
  - String createdAt
  - String updatedAt
  + getOwnerId() : Long
  + getStatus() : ItemStatus
  + isOwnedBy(long) : boolean
  + withId(long) : Item
  + withDetails(...) : Item
}

User --> UserRole
Item --> ItemCategory
Item --> ItemStatus

interface UserDao {
  + insert(User) : User
  + findById(long) : Optional<User>
  + findByUsername(String) : Optional<User>
  + findAll() : List<User>
  + updatePassword(long, String, String) : boolean
  + updateNickname(long, String) : boolean
  + updateCreditScore(long, double) : boolean
  + deleteById(long) : boolean
  + existsByUsername(String) : boolean
  + count() : long
}

interface ItemDao {
  + insert(Item) : Item
  + findById(long) : Optional<Item>
  + findAll() : List<Item>
  + findByOwner(long) : List<Item>
  + search(String, String, Double, Double) : List<Item>
  + update(Item) : boolean
  + updateStatus(long, ItemStatus) : boolean
  + deleteById(long) : boolean
  + count() : long
}

abstract class BaseDao {
  # execute(SqlExecutor<T>) : T
  # executeInTransaction(TransactionExecutor<T>) : T
}

class UserDaoImpl extends BaseDao implements UserDao
class ItemDaoImpl extends BaseDao implements ItemDao

class DaoFactory {
  + {static} getUserDao() : UserDao
  + {static} getItemDao() : ItemDao
}

class DatabaseManager {
  - {static} DatabaseManager instance
  - String url
  + {static} getInstance() : DatabaseManager
  + initialize(String) : void
  + getConnection() : Connection
  + {static} reset() : void
}

class DbInitializer {
  + {static} initSchema() : void
}

class UserService {
  - UserDao userDao
  + register(String, String, String) : User
  + login(String, String) : User
  + findById(long) : User
  + changePassword(long, String, String) : void
  + updateCreditScore(long, double) : void
}

class ItemService {
  - ItemDao itemDao
  - UserDao userDao
  + publishItem(long, String, ItemCategory, String, double, String) : Item
  + updateItem(...) : Item
  + delistItem(long, long) : void
  + search(String, ItemCategory, Double, Double) : List<Item>
}

class PasswordUtils {
  + {static} generateSalt() : String
  + {static} hash(String, String) : String
  + {static} verify(String, String, String) : boolean
}

class ValidationUtils {
  + {static} validateUsername(String) : String
  + {static} validatePassword(String) : String
  + {static} validateNickname(String) : String
  + {static} validatePrice(double) : double
  + {static} validateItemName(String) : String
}

class ServiceException
class DataAccessException

UserService --> UserDao
ItemService --> ItemDao
ItemService --> UserDao
DaoFactory ..> UserDaoImpl
DaoFactory ..> ItemDaoImpl
BaseDao ..> DatabaseManager
DbInitializer ..> DatabaseManager
UserService ..> PasswordUtils
UserService ..> ValidationUtils
ItemService ..> ValidationUtils
UserService ..> ServiceException
ItemService ..> ServiceException
BaseDao ..> DataAccessException

@enduml
```

## 3. 时序图

### 3.1 用户注册

```plantuml
@startuml
actor 用户 as U
participant "UserService" as US
participant "UserDao" as UD
database "SQLite" as DB

U -> US : register(username, password, nickname)
US -> US : validateUsername / validatePassword / validateNickname
US -> UD : existsByUsername(username)
UD -> DB : SELECT
DB --> UD : false
US -> US : generateSalt(); hash(password, salt)
US -> UD : insert(User)
UD -> DB : INSERT
DB --> UD : 自增id
UD --> US : User(id)
US --> U : User(注册成功)
@enduml
```

### 3.2 用户登录

```plantuml
@startuml
actor 用户 as U
participant "UserService" as US
participant "UserDao" as UD
database "SQLite" as DB

U -> US : login(username, password)
US -> US : 非空校验
US -> UD : findByUsername(username)
UD -> DB : SELECT
DB --> UD : User(含 hash、salt)
UD --> US : User
US -> US : verify(password, salt, hash)
alt 校验通过
  US --> U : User(登录成功)
else 校验失败
  US --> U : 抛 ServiceException("用户名或密码错误")
end
@enduml
```

### 3.3 发布物品

```plantuml
@startuml
actor 用户 as U
participant "ItemService" as IS
participant "UserDao" as UD
participant "ItemDao" as ID
database "SQLite" as DB

U -> IS : publishItem(ownerId, name, category, description, price, tags)
IS -> IS : 校验名称/价格/分类
IS -> UD : findById(ownerId)
UD -> DB : SELECT
DB --> UD : 存在
IS -> ID : insert(Item)
ID -> DB : INSERT
DB --> ID : 自增id
ID --> IS : Item(id)
IS --> U : Item(发布成功)
@enduml
```

### 3.4 物品检索

```plantuml
@startuml
actor 用户 as U
participant "ItemService" as IS
participant "ItemDao" as ID
database "SQLite" as DB

U -> IS : search(keyword, category, minPrice, maxPrice)
IS -> IS : 校验价格区间合法性
IS -> ID : search(keyword, category, minPrice, maxPrice)
ID -> DB : SELECT (动态 WHERE)
DB --> ID : 结果集
ID --> IS : List<Item>
IS --> U : 物品列表
@enduml
```
