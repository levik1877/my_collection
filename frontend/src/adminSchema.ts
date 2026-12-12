export type AdminField={name:string;type:string;relation?:string;multiple?:boolean;options?:string[];readOnly?:boolean;required?:boolean;maxLength?:number;defaultValue?:string|boolean}
export type AdminTable={name:string;entity:string;fields:AdminField[]}
// Fields mirror JPA entities. Password hashes and immutable inverse relations are excluded.
export const adminTables:AdminTable[]=[
  {
    "name": "ban",
    "entity": "BanEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "message",
        "type": "text",
        "maxLength": 4000,
        "required": true
      },
      {
        "name": "time",
        "type": "datetime-local"
      },
      {
        "name": "moderator",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "bannedAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "BANNED",
          "UNBANNED"
        ],
        "defaultValue": "BANNED",
        "required": true
      },
      {
        "name": "postReport",
        "type": "relation",
        "relation": "post_report",
        "multiple": false
      },
      {
        "name": "commentReport",
        "type": "relation",
        "relation": "comment_report",
        "multiple": false
      }
    ]
  },
  {
    "name": "city",
    "entity": "CityEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "country",
        "type": "relation",
        "relation": "country",
        "multiple": false,
        "required": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "collection",
    "entity": "CollectionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "owner",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "description",
        "type": "text"
      },
      {
        "name": "coverFile",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": false
      },
      {
        "name": "visibility",
        "type": "enum",
        "options": [
          "PUBLIC",
          "PRIVATE"
        ],
        "defaultValue": "PUBLIC",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "BLOCKED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "date",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "date",
        "readOnly": true
      },
      {
        "name": "tags",
        "type": "relation",
        "relation": "tag",
        "multiple": true
      },
      {
        "name": "likeCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "collection_auction",
    "entity": "CollectionAuctionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "collection",
        "type": "relation",
        "relation": "collection",
        "multiple": false,
        "required": true
      },
      {
        "name": "startingPrice",
        "type": "number",
        "required": true
      },
      {
        "name": "bidStep",
        "type": "number",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED",
          "ACTIVE",
          "FINISHED",
          "CANCELLED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "startsAt",
        "type": "datetime-local",
        "required": true
      },
      {
        "name": "endsAt",
        "type": "datetime-local",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "bids",
        "type": "relation",
        "relation": "collection_auction_bid",
        "multiple": true
      }
    ]
  },
  {
    "name": "collection_auction_bid",
    "entity": "CollectionAuctionBidEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "amount",
        "type": "number",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "comment",
    "entity": "CommentEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "post",
        "type": "relation",
        "relation": "post",
        "multiple": false,
        "required": true
      },
      {
        "name": "author",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "parent",
        "type": "relation",
        "relation": "comment",
        "multiple": false
      },
      {
        "name": "body",
        "type": "text",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "upvoteCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "downvoteCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "media",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": true
      }
    ]
  },
  {
    "name": "comment_report",
    "entity": "CommentReportEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "comment",
        "type": "relation",
        "relation": "comment",
        "multiple": false,
        "required": true
      },
      {
        "name": "message",
        "type": "text",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "author",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "readOnly": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      }
    ]
  },
  {
    "name": "comment_vote",
    "entity": "CommentVoteEntity",
    "fields": [
      {
        "name": "target",
        "type": "relation",
        "relation": "comment",
        "multiple": false,
        "required": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "value",
        "type": "number",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "community",
    "entity": "CommunityEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "description",
        "type": "text"
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "type",
        "type": "enum",
        "options": [
          "PERSONAL",
          "COMMUNITY"
        ],
        "defaultValue": "COMMUNITY",
        "required": true
      },
      {
        "name": "ownerId",
        "type": "number"
      },
      {
        "name": "tags",
        "type": "relation",
        "relation": "tag",
        "multiple": true
      },
      {
        "name": "avatarFile",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": false
      }
    ]
  },
  {
    "name": "country",
    "entity": "CountryEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "iconFile",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "file_type",
    "entity": "FileTypeEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "extension",
        "type": "text",
        "maxLength": 50,
        "required": true
      },
      {
        "name": "category",
        "type": "enum",
        "options": [
          "IMAGE",
          "VIDEO",
          "FILE"
        ],
        "maxLength": 50,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "item",
    "entity": "ItemEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "collectionId",
        "type": "relation",
        "relation": "collection",
        "multiple": false,
        "required": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "description",
        "type": "text"
      },
      {
        "name": "visibility",
        "type": "enum",
        "options": [
          "PUBLIC",
          "PRIVATE"
        ],
        "defaultValue": "PUBLIC",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "BLOCKED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "tags",
        "type": "relation",
        "relation": "tag",
        "multiple": true
      },
      {
        "name": "images",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": true
      },
      {
        "name": "likeCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "item_auction",
    "entity": "ItemAuctionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "item",
        "type": "relation",
        "relation": "item",
        "multiple": false,
        "required": true
      },
      {
        "name": "startingPrice",
        "type": "number",
        "required": true
      },
      {
        "name": "bidStep",
        "type": "number",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED",
          "ACTIVE",
          "FINISHED",
          "CANCELLED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "startsAt",
        "type": "datetime-local",
        "required": true
      },
      {
        "name": "endsAt",
        "type": "datetime-local",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "bids",
        "type": "relation",
        "relation": "item_auction_bid",
        "multiple": true
      }
    ]
  },
  {
    "name": "item_auction_bid",
    "entity": "ItemAuctionBidEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "amount",
        "type": "number",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "location",
    "entity": "LocationEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "country",
        "type": "relation",
        "relation": "country",
        "multiple": false,
        "required": true
      },
      {
        "name": "city",
        "type": "relation",
        "relation": "city",
        "multiple": false,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "post",
    "entity": "PostEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "author",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "community",
        "type": "relation",
        "relation": "community",
        "multiple": false,
        "required": true
      },
      {
        "name": "title",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "body",
        "type": "text",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "upvoteCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "downvoteCount",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "BLOCKED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "tags",
        "type": "relation",
        "relation": "tag",
        "multiple": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "media",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": true
      }
    ]
  },
  {
    "name": "post_report",
    "entity": "PostReportEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "post",
        "type": "relation",
        "relation": "post",
        "multiple": false,
        "required": true
      },
      {
        "name": "message",
        "type": "text",
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "author",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "readOnly": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      }
    ]
  },
  {
    "name": "post_vote",
    "entity": "PostVoteEntity",
    "fields": [
      {
        "name": "target",
        "type": "relation",
        "relation": "post",
        "multiple": false,
        "required": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "value",
        "type": "number",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "profile",
    "entity": "ProfileEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "owner",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "publicName",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "avatarFile",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": false
      },
      {
        "name": "coverFile",
        "type": "relation",
        "relation": "uploaded_file",
        "multiple": false
      },
      {
        "name": "location",
        "type": "relation",
        "relation": "location",
        "multiple": false
      },
      {
        "name": "reputation",
        "type": "number",
        "defaultValue": "0",
        "required": true
      },
      {
        "name": "description",
        "type": "text",
        "maxLength": 4000
      },
      {
        "name": "updateAt",
        "type": "date",
        "readOnly": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "community",
        "type": "relation",
        "relation": "community",
        "multiple": false,
        "required": true
      },
      {
        "name": "subscriberCount",
        "type": "number",
        "defaultValue": "0",
        "readOnly": true,
        "required": true
      }
    ]
  },
  {
    "name": "profile_subscription",
    "entity": "ProfileSubscriptionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "user",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "profile",
        "type": "relation",
        "relation": "profile",
        "multiple": false,
        "required": true
      },
      {
        "name": "subscribeAt",
        "type": "datetime-local",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "request_collection",
    "entity": "RequestCollectionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "salesCollection",
        "type": "relation",
        "relation": "sales_collection",
        "multiple": false,
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "createAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      },
      {
        "name": "checkedMessage",
        "type": "text",
        "maxLength": 4000
      }
    ]
  },
  {
    "name": "request_collection_auction",
    "entity": "RequestCollectionAuctionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "collectionAuction",
        "type": "relation",
        "relation": "collection_auction",
        "multiple": false,
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "createAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      },
      {
        "name": "checkedMessage",
        "type": "text",
        "maxLength": 4000
      }
    ]
  },
  {
    "name": "request_item",
    "entity": "RequestItemEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "salesItem",
        "type": "relation",
        "relation": "sales_item",
        "multiple": false,
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "createAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      },
      {
        "name": "checkedMessage",
        "type": "text",
        "maxLength": 4000
      }
    ]
  },
  {
    "name": "request_item_auction",
    "entity": "RequestItemAuctionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "itemAuction",
        "type": "relation",
        "relation": "item_auction",
        "multiple": false,
        "required": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "checkerModerator",
        "type": "relation",
        "relation": "user",
        "multiple": false
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "createAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "checkedAt",
        "type": "datetime-local"
      },
      {
        "name": "checkedMessage",
        "type": "text",
        "maxLength": 4000
      }
    ]
  },
  {
    "name": "role",
    "entity": "RoleEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 50,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "sales_collection",
    "entity": "SalesCollectionEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "collection",
        "type": "relation",
        "relation": "collection",
        "multiple": false,
        "required": true
      },
      {
        "name": "price",
        "type": "number",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "location",
        "type": "text",
        "maxLength": 1000
      }
    ]
  },
  {
    "name": "sales_item",
    "entity": "SalesItemEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "item",
        "type": "relation",
        "relation": "item",
        "multiple": false,
        "required": true
      },
      {
        "name": "price",
        "type": "number",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updatedAt",
        "type": "datetime-local",
        "readOnly": true
      },
      {
        "name": "status",
        "type": "enum",
        "options": [
          "PENDING",
          "APPROVED",
          "REJECTED"
        ],
        "defaultValue": "PENDING",
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      },
      {
        "name": "location",
        "type": "text",
        "maxLength": 1000
      }
    ]
  },
  {
    "name": "tag",
    "entity": "TagEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "uploaded_file",
    "entity": "UploadedFileEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "uploader",
        "type": "relation",
        "relation": "user",
        "multiple": false,
        "required": true
      },
      {
        "name": "uri",
        "type": "text",
        "required": true
      },
      {
        "name": "name",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "type",
        "type": "relation",
        "relation": "file_type",
        "multiple": false,
        "required": true
      },
      {
        "name": "sizeByte",
        "type": "number",
        "required": true
      },
      {
        "name": "createdAt",
        "type": "datetime-local",
        "readOnly": true,
        "required": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  },
  {
    "name": "user",
    "entity": "UserEntity",
    "fields": [
      {
        "name": "id",
        "type": "number",
        "readOnly": true
      },
      {
        "name": "roles",
        "type": "relation",
        "relation": "role",
        "multiple": true
      },
      {
        "name": "username",
        "type": "text",
        "maxLength": 50,
        "required": true
      },
      {
        "name": "email",
        "type": "text",
        "maxLength": 255,
        "required": true
      },
      {
        "name": "emailVerifiedAt",
        "type": "date"
      },
      {
        "name": "createdAt",
        "type": "date",
        "readOnly": true,
        "required": true
      },
      {
        "name": "updateAt",
        "type": "date",
        "readOnly": true
      },
      {
        "name": "lastLoginAt",
        "type": "date",
        "readOnly": true
      },
      {
        "name": "isDeleted",
        "type": "boolean",
        "defaultValue": false,
        "required": true
      }
    ]
  }
]
