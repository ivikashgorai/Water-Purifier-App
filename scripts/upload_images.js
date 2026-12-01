const cloudinary = require("cloudinary").v2;
const fs = require("fs");
const path = require("path");

// Fill in your free Cloudinary credentials or set env vars:
// CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET
cloudinary.config({
  cloud_name: process.env.CLOUDINARY_CLOUD_NAME || "YOUR_CLOUD_NAME",
  api_key: process.env.CLOUDINARY_API_KEY || "YOUR_API_KEY",
  api_secret: process.env.CLOUDINARY_API_SECRET || "YOUR_API_SECRET",
});

const imagesDir = path.join(__dirname, "images");
const productsPath = path.join(__dirname, "products.json");

async function uploadAndPatch() {
  if (!fs.existsSync(imagesDir)) {
    console.error("Create a scripts/images/ folder with <product-id>.jpg/.png files first.");
    process.exit(1);
  }

  const products = JSON.parse(fs.readFileSync(productsPath, "utf8"));
  const files = fs.readdirSync(imagesDir);
  let updated = 0;

  for (const product of products) {
    const match = files.find((f) => path.parse(f).name === product.id);
    if (!match) {
      console.warn(`No local image found for ${product.id}, skipping.`);
      continue;
    }

    const res = await cloudinary.uploader.upload(path.join(imagesDir, match), {
      folder: "water-purifier",
      public_id: product.id,
      overwrite: true,
    });
    product.imageUrl = res.secure_url;
    updated++;
    console.log(`Uploaded ${product.id} -> ${res.secure_url}`);
  }

  fs.writeFileSync(productsPath, JSON.stringify(products, null, 2));
  console.log(`Updated ${updated} product imageUrls in products.json.`);
}

uploadAndPatch().catch((err) => {
  console.error("Upload failed:", err);
  process.exit(1);
});
